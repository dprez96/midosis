import { useState } from 'react'
import { ValidacionRequerida, type ApiDeCorreccion, type ApiDeEmision } from '../api/cliente'
import type { CorreccionEnCurso } from '../dominio/correccion'
import { CONSENTIMIENTO, type CodigoEmitido, type LineaParaEmitir } from '../dominio/emision'
import { intentosDelNavegador, type RegistroDeIntentos } from '../dominio/intentos'
import { Comprobante } from './Comprobante'

interface Props {
  api: ApiDeEmision & ApiDeCorreccion
  /** Si se está corrigiendo un tratamiento (HU-33), se emite el código de reemplazo. */
  correccion?: CorreccionEnCurso | null
  /** Null mientras falte registrar la posología o la entrega de algún producto. */
  lineas: LineaParaEmitir[] | null
  retiro: string
  /** Hora de la aceptación del consentimiento; las pruebas la fijan. */
  ahora?: () => Date
  /** Dónde queda cada emisión fallida; por omisión, este navegador. */
  intentos?: RegistroDeIntentos
  alTerminar: () => void
  /** Se llama cuando el código quedó emitido. */
  alEmitir?: () => void
  /** El token del químico farmacéutico que valida en el mesón (HU-32). */
  validar?: (correo: string, clave: string) => Promise<string>
}

type Paso =
  | { tipo: 'listo' }
  | { tipo: 'consentimiento' }
  | { tipo: 'emitiendo' }
  | { tipo: 'emitido'; emitido: CodigoEmitido }
  | { tipo: 'rechazado' }
  | { tipo: 'fallo'; mensaje: string }
  | { tipo: 'validacion'; motivos: string[] }

/**
 * Cierre de la atención: el consentimiento del paciente (HU-05) y la emisión del código con su
 * comprobante (HU-01). Ninguna rama impide entregar el medicamento: si el paciente no acepta o
 * MiDosis no responde, la atención se cierra igual, sin código (RN-11).
 */
export function Emision({
  api,
  correccion = null,
  lineas,
  retiro,
  ahora = () => new Date(),
  intentos = intentosDelNavegador,
  alTerminar,
  alEmitir = () => {},
  validar = async () => {
    throw new Error('La validación no está disponible.')
  },
}: Props) {
  const [paso, setPaso] = useState<Paso>({ tipo: 'listo' })

  async function emitir(aEmitir: LineaParaEmitir[], validacion?: string) {
    setPaso({ tipo: 'emitiendo' })
    try {
      const consentimiento = { version: CONSENTIMIENTO.version, aceptadoEn: ahora().toISOString() }
      const emitido = correccion
        ? await api.corregir(correccion.original, correccion.motivo, correccion.instruccion, aEmitir, consentimiento)
        : await api.emitir(aEmitir, consentimiento, validacion)
      setPaso({ tipo: 'emitido', emitido })
      alEmitir()
    } catch (error) {
      // No es una falla: falta la validación del químico farmacéutico (HU-32).
      if (error instanceof ValidacionRequerida) {
        setPaso({ tipo: 'validacion', motivos: error.motivos })
        return
      }
      const mensaje = error instanceof Error ? error.message : 'No se pudo emitir el código.'
      intentos.anotar({
        en: ahora().toISOString(),
        productos: aEmitir.map((l) => l.producto.nombre),
        motivo: mensaje,
      })
      setPaso({ tipo: 'fallo', mensaje })
    }
  }

  if (paso.tipo === 'emitido' && lineas) {
    return <Comprobante emitido={paso.emitido} lineas={lineas} retiro={retiro} alTerminar={alTerminar} />
  }

  return (
    <section className="tarjeta" aria-labelledby="titulo-emision">
      <h2 id="titulo-emision">{correccion ? 'Código de reemplazo' : 'Código de tratamiento'}</h2>

      {paso.tipo === 'listo' && (
        <>
          {lineas === null && (
            <p className="secundario">Registre la posología y la entrega de cada producto para emitir el código.</p>
          )}
          <button
            type="button"
            className="primario"
            disabled={lineas === null}
            onClick={() => setPaso({ tipo: 'consentimiento' })}
          >
            {correccion ? 'Emitir código de reemplazo' : 'Emitir código'}
          </button>
        </>
      )}

      {paso.tipo === 'consentimiento' && lineas && (
        <div role="group" aria-labelledby="titulo-consentimiento" className="consentimiento">
          <h3 id="titulo-consentimiento">Lea al paciente</h3>
          {CONSENTIMIENTO.parrafos.map((p) => (
            <p key={p}>{p}</p>
          ))}
          <p className="secundario">Versión del texto: {CONSENTIMIENTO.version}</p>
          <div className="fila">
            <button type="button" className="primario" onClick={() => void emitir(lineas)}>
              El paciente acepta
            </button>
            <button type="button" onClick={() => setPaso({ tipo: 'rechazado' })}>
              El paciente no acepta
            </button>
          </div>
        </div>
      )}

      {paso.tipo === 'emitiendo' && <p className="secundario">Emitiendo el código…</p>}

      {paso.tipo === 'validacion' && lineas && (
        <ValidacionDelQf
          motivos={paso.motivos}
          validar={validar}
          alValidar={(token) => void emitir(lineas, token)}
          alCerrarSinCodigo={alTerminar}
        />
      )}

      {paso.tipo === 'rechazado' && (
        <>
          <p className="aviso aviso-info" role="status">
            No se emitirá código. Entregue los medicamentos con normalidad.
          </p>
          <button type="button" onClick={alTerminar}>
            Cerrar la atención
          </button>
        </>
      )}

      {paso.tipo === 'fallo' && (
        <>
          <p className="aviso aviso-error" role="alert">
            {paso.mensaje} Entregue los medicamentos con normalidad; el código se puede emitir después. El intento quedó
            anotado en «Códigos emitidos».
          </p>
          <div className="fila">
            {lineas && (
              <button type="button" className="primario" onClick={() => void emitir(lineas)}>
                Intentar de nuevo
              </button>
            )}
            <button type="button" onClick={alTerminar}>
              Cerrar la atención sin código
            </button>
          </div>
        </>
      )}
    </section>
  )
}

/**
 * La validación farmacéutica en el mesón (HU-32): el químico farmacéutico revisa los motivos y
 * escribe su correo y contraseña. La sesión de quien atiende sigue abierta; la del químico
 * farmacéutico no queda guardada.
 */
function ValidacionDelQf({
  motivos,
  validar,
  alValidar,
  alCerrarSinCodigo,
}: {
  motivos: string[]
  validar: (correo: string, clave: string) => Promise<string>
  alValidar: (token: string) => void
  alCerrarSinCodigo: () => void
}) {
  const [correo, setCorreo] = useState('')
  const [clave, setClave] = useState('')
  const [validando, setValidando] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function enviar() {
    setValidando(true)
    setError(null)
    try {
      const token = await validar(correo.trim(), clave)
      setClave('')
      alValidar(token)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo validar.')
      setValidando(false)
    }
  }

  return (
    <form
      className="consentimiento"
      aria-labelledby="titulo-validacion"
      onSubmit={(e) => {
        e.preventDefault()
        void enviar()
      }}
    >
      <h3 id="titulo-validacion">Validación del químico farmacéutico</h3>
      <p>Antes de emitir, un químico farmacéutico debe revisar la posología:</p>
      <ul>
        {motivos.map((m) => (
          <li key={m}>{m}</li>
        ))}
      </ul>
      <label htmlFor="correo-qf">Correo del químico farmacéutico</label>
      <input id="correo-qf" type="email" autoComplete="off" value={correo} onChange={(e) => setCorreo(e.target.value)} />
      <label htmlFor="clave-qf">Contraseña</label>
      <input
        id="clave-qf"
        type="password"
        autoComplete="off"
        value={clave}
        onChange={(e) => setClave(e.target.value)}
      />
      {error && (
        <p className="aviso aviso-error" role="alert">
          {error}
        </p>
      )}
      <div className="fila">
        <button type="submit" className="primario" disabled={validando || !correo.trim() || !clave}>
          {validando ? 'Validando…' : 'Validar y emitir'}
        </button>
        <button type="button" disabled={validando} onClick={alCerrarSinCodigo}>
          Cerrar la atención sin código
        </button>
      </div>
    </form>
  )
}
