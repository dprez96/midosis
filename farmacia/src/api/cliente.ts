import type { Producto } from '../dominio/catalogo'
import { peticionDeEmision, type CodigoEmitido, type Consentimiento, type LineaParaEmitir } from '../dominio/emision'
import type { Instruccion } from '../dominio/correccion'
import type { Plantilla, Posologia } from '../dominio/posologia'

/** Error de una llamada a core, con un mensaje que se puede mostrar en el mesón. */
export class ErrorDeApi extends Error {
  readonly estado: number

  constructor(estado: number, mensaje: string) {
    super(mensaje)
    this.name = 'ErrorDeApi'
    this.estado = estado
  }
}

/** Core pide la validación de un químico farmacéutico antes de emitir (HU-32). */
export class ValidacionRequerida extends ErrorDeApi {
  readonly motivos: string[]

  constructor(mensaje: string, motivos: string[]) {
    super(409, mensaje)
    this.name = 'ValidacionRequerida'
    this.motivos = motivos
  }
}

export type ObtenerToken = () => Promise<string>

export interface ApiDeCatalogo {
  /** El producto del código, o null si no está en el catálogo de la comuna. */
  buscarProducto(gtin: string): Promise<Producto | null>
  /** Búsqueda manual asistida por nombre, principio activo o comienzo del código. */
  buscarPorTexto(texto: string, cancelacion?: AbortSignal): Promise<Producto[]>
}

export interface ApiDePlantillas {
  listarPlantillas(gtin: string): Promise<Plantilla[]>
  /** Solo el químico farmacéutico; core responde 403 a cualquier otro rol y 409 si ya existe. */
  crearPlantilla(gtin: string, posologia: Posologia): Promise<Plantilla>
}

export interface ApiDeEmision {
  /**
   * Emite el código de la atención (HU-01). Core responde 503 si la emisión no está disponible,
   * y falla con [ValidacionRequerida] si la posología necesita la validación de un químico
   * farmacéutico: se repite con [validacion], su token (HU-32).
   */
  emitir(lineas: LineaParaEmitir[], consentimiento: Consentimiento, validacion?: string): Promise<CodigoEmitido>
}

/** Una emisión de la comuna que todavía se puede canjear (HU-07). */
export interface EmisionReciente {
  id: string
  emitidaEn: string
  expiraEn: string
  /** Nombres de los productos, para que el mesón reconozca la atención. */
  productos: string[]
  revocadaEn: string | null
  /** Por producto: duración indicada, días que cubre lo entregado y cuánto se entregó. */
  detalle: ProductoEmitido[]
  /** Si la emitió quien está consultando. Los demás usuarios no se identifican. */
  emitidaPorUsted: boolean
  /** Si un químico farmacéutico validó la posología en el mesón. */
  validada: boolean
  motivoRevocacion: string | null
  /** Falso si el paciente ya cargó el tratamiento con el código corto o si se revocó. */
  codigoCortoDisponible: boolean
  /** El jti del código de reemplazo, si se corrigió. */
  corregidaPor: string | null
  /** El jti del código que esta emisión corrige, si es un reemplazo. */
  reemplazaA: string | null
}

export interface ProductoEmitido {
  nombre: string
  duracionIndicadaDias: number
  coberturaDias: number
  dosisEntregadas: number
  /** Comprimidos, ml o inhalaciones; las emisiones antiguas no lo guardaban. */
  unidadesEntregadas: number | null
}

export interface ApiDeRevocacion {
  /** Las emisiones vigentes o recién revocadas de la comuna, de la más nueva a la más antigua. */
  recientes(): Promise<EmisionReciente[]>
  /** Core responde 409 si ya estaba revocada o venció, y 404 si no existe en la comuna. */
  revocar(id: string, motivo: string): Promise<void>
}

/** Una emisión encontrada por su referencia (HU-33), también si ya venció. */
export interface EmisionEncontrada {
  id: string
  emitidaEn: string
  productos: string[]
  revocadaEn: string | null
  /** El jti del código de reemplazo, si ya se corrigió. */
  corregidaPor: string | null
}

export interface ApiDeCorreccion {
  /** Solo el químico farmacéutico; core responde 400 si la referencia no son 8 caracteres válidos. */
  buscarPorReferencia(referencia: string): Promise<EmisionEncontrada[]>
  /**
   * Emite el código de reemplazo del [original]. Core responde 409 si ya se había corregido y
   * 404 si no existe en la comuna.
   */
  corregir(
    original: string,
    motivo: string,
    instruccion: Instruccion,
    lineas: LineaParaEmitir[],
    consentimiento: Consentimiento,
  ): Promise<CodigoEmitido>
}

/** Un archivo descargado de core, con el nombre que propone. */
export interface Descarga {
  nombre: string
  contenido: Blob
}

export interface ApiDeExportacion {
  /** Solo el administrador comunal; core responde 403 a cualquier otro rol (HU-29). */
  exportar(): Promise<Descarga>
}

/** La demanda proyectada de la comuna (HU-27), tal como la entrega core. */
export interface DemandaProyectada {
  /** El lunes de cada semana, AAAA-MM-DD. */
  semanas: string[]
  productos: { gtin: string; nombre: string; unidades: number[]; tasaDeRetorno: number }[]
  supuesto: string
  desviacion: { gtin: string; nombre: string; semana: string; proyectado: number; real: number }[]
}

export interface ApiDeDemanda {
  /** Solo el químico farmacéutico; core responde 403 a cualquier otro rol. */
  demanda(): Promise<DemandaProyectada>
}

export type ApiDelMeson = ApiDeCatalogo &
  ApiDePlantillas &
  ApiDeEmision &
  ApiDeRevocacion &
  ApiDeDemanda &
  ApiDeCorreccion &
  ApiDeExportacion

const MENSAJES_POR_ESTADO: Record<number, string> = {
  401: 'La sesión expiró. Vuelva a iniciar sesión.',
  403: 'Su perfil no tiene permiso para esta acción.',
}

function mensajePorEstado(estado: number): string {
  const conocido = MENSAJES_POR_ESTADO[estado]
  if (conocido) return conocido
  if (estado >= 500) return 'El servidor no respondió como se esperaba. Intente de nuevo en un momento.'
  return `La solicitud no se pudo completar (${estado}).`
}

/**
 * Cliente de core. Cada llamada lleva el token de la sesión: core saca de él la comuna y
 * el rol, así que la aplicación nunca los envía por su cuenta.
 */
export function crearApi(obtenerToken: ObtenerToken, base = '/api'): ApiDelMeson {
  async function pedir<T>(ruta: string, opciones: RequestInit = {}): Promise<T> {
    return (await (await llamar(ruta, opciones)).json()) as T
  }

  /** La llamada a core con el token; falla con [ErrorDeApi] si no responde 2xx. */
  async function llamar(ruta: string, opciones: RequestInit = {}, acepta = 'application/json'): Promise<Response> {
    const token = await obtenerToken()
    let respuesta: Response
    try {
      respuesta = await fetch(`${base}${ruta}`, {
        ...opciones,
        headers: {
          Accept: acepta,
          Authorization: `Bearer ${token}`,
          ...(opciones.body !== undefined ? { 'Content-Type': 'application/json' } : {}),
        },
      })
    } catch (error) {
      if (opciones.signal?.aborted) throw error
      throw new ErrorDeApi(0, 'No hay conexión con el servidor de MiDosis.')
    }
    if (!respuesta.ok) {
      const cuerpo = (await respuesta.json().catch(() => null)) as { error?: unknown; codigo?: unknown; motivos?: unknown } | null
      const mensaje = typeof cuerpo?.error === 'string' ? cuerpo.error : mensajePorEstado(respuesta.status)
      if (cuerpo?.codigo === 'validacion-requerida' && Array.isArray(cuerpo.motivos)) {
        throw new ValidacionRequerida(mensaje, cuerpo.motivos.filter((m): m is string => typeof m === 'string'))
      }
      throw new ErrorDeApi(respuesta.status, mensaje)
    }
    return respuesta
  }

  return {
    async buscarProducto(gtin) {
      try {
        return await pedir<Producto>(`/catalogo/productos/${encodeURIComponent(gtin)}`)
      } catch (error) {
        if (error instanceof ErrorDeApi && error.estado === 404) return null
        throw error
      }
    },

    buscarPorTexto(texto, cancelacion) {
      return pedir<Producto[]>(`/catalogo/productos?texto=${encodeURIComponent(texto)}`, { signal: cancelacion })
    },

    listarPlantillas(gtin) {
      return pedir<Plantilla[]>(`/catalogo/productos/${encodeURIComponent(gtin)}/plantillas`)
    },

    crearPlantilla(gtin, posologia) {
      return pedir<Plantilla>(`/catalogo/productos/${encodeURIComponent(gtin)}/plantillas`, {
        method: 'POST',
        body: JSON.stringify(posologia),
      })
    },

    emitir(lineas, consentimiento, validacion) {
      return pedir<CodigoEmitido>('/emisiones', {
        method: 'POST',
        body: JSON.stringify({
          ...peticionDeEmision(lineas, consentimiento),
          ...(validacion ? { validacion: { token: validacion } } : {}),
        }),
      })
    },

    recientes() {
      return pedir<EmisionReciente[]>('/emisiones/recientes')
    },

    buscarPorReferencia(ref) {
      return pedir<EmisionEncontrada[]>(`/emisiones/referencia/${encodeURIComponent(ref)}`)
    },

    corregir(original, motivo, instruccion, lineas, consentimiento) {
      return pedir<CodigoEmitido>(`/emisiones/${encodeURIComponent(original)}/correccion`, {
        method: 'POST',
        body: JSON.stringify({ ...peticionDeEmision(lineas, consentimiento), motivo, instruccion }),
      })
    },

    demanda() {
      return pedir<DemandaProyectada>('/demanda')
    },

    async exportar() {
      // Acepta también JSON: los errores de core vienen así.
      const respuesta = await llamar('/exportacion', {}, 'application/zip, application/json')
      const disposicion = respuesta.headers.get('Content-Disposition') ?? ''
      const nombre = /filename="([^"]+)"/.exec(disposicion)?.[1] ?? 'midosis-exportacion.zip'
      return { nombre, contenido: await respuesta.blob() }
    },

    async revocar(id, motivo) {
      await pedir<unknown>(`/emisiones/${encodeURIComponent(id)}/revocacion`, {
        method: 'POST',
        body: JSON.stringify({ motivo }),
      })
    },
  }
}
