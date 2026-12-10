import type { DemandaProyectada } from '../api/cliente'
import type { Celda } from './excel'

/** Meta del indicador KPI-05: bajo esta tasa de retorno, el producto se revisa. */
export const TASA_MINIMA = 0.7

/** Desviación sostenida de las últimas 4 semanas sobre la que conviene revisar la proyección. */
export const DESVIACION_MAXIMA = 0.2

type Producto = DemandaProyectada['productos'][number]

export interface Indicadores {
  /** Unidades que se espera retirar en las próximas 4 semanas: lo que hay que tener para el próximo pedido. */
  proximas4: number
  /** La semana con más unidades proyectadas, o null si no hay ninguna. */
  pico: { semana: string; unidades: number } | null
  /** Productos con tasa de retorno bajo la meta: posible abandono. */
  tasaBaja: number
}

/** Unidades por semana sumando todos los productos, o solo [gtin] si se indica. */
export function totalesPorSemana(demanda: DemandaProyectada, gtin: string | null = null): number[] {
  const productos = gtin === null ? demanda.productos : demanda.productos.filter((p) => p.gtin === gtin)
  return demanda.semanas.map((_, i) => productos.reduce((suma, p) => suma + (p.unidades[i] ?? 0), 0))
}

export function indicadores(demanda: DemandaProyectada): Indicadores {
  const totales = totalesPorSemana(demanda)
  const proximas4 = totales.slice(0, 4).reduce((a, b) => a + b, 0)
  const maximo = Math.max(0, ...totales)
  const semanaPico = demanda.semanas[totales.indexOf(maximo)]
  const pico = maximo > 0 && semanaPico !== undefined ? { semana: semanaPico, unidades: maximo } : null
  return {
    proximas4,
    pico,
    tasaBaja: demanda.productos.filter((p) => p.tasaDeRetorno < TASA_MINIMA).length,
  }
}

/** Por qué un producto pide atención del químico farmacéutico. */
export interface Atencion {
  producto: Producto
  motivos: string[]
}

/**
 * Productos con tasa de retorno bajo la meta o cuya proyección se alejó más de un 20 % de lo
 * retirado en las últimas 4 semanas, hacia arriba o hacia abajo.
 */
export function requierenAtencion(demanda: DemandaProyectada): Atencion[] {
  return demanda.productos.flatMap((producto) => {
    const motivos: string[] = []
    if (producto.tasaDeRetorno < TASA_MINIMA) {
      motivos.push(`Tasa de retorno de ${porcentaje(producto.tasaDeRetorno)}, bajo la meta de ${porcentaje(TASA_MINIMA)}: posible abandono.`)
    }
    const suyas = demanda.desviacion.filter((d) => d.gtin === producto.gtin)
    const proyectado = suyas.reduce((a, d) => a + d.proyectado, 0)
    const real = suyas.reduce((a, d) => a + d.real, 0)
    if (proyectado > 0 && Math.abs(real - proyectado) / proyectado > DESVIACION_MAXIMA) {
      motivos.push(
        real > proyectado
          ? `Se retiró un ${porcentaje((real - proyectado) / proyectado)} más de lo proyectado en las últimas 4 semanas.`
          : `Se retiró un ${porcentaje((proyectado - real) / proyectado)} menos de lo proyectado en las últimas 4 semanas.`,
      )
    }
    return motivos.length > 0 ? [{ producto, motivos }] : []
  })
}

/** «85 %», con el espacio de la norma en español. */
export function porcentaje(fraccion: number): string {
  return `${Math.round(fraccion * 100)} %`
}

/** El lunes de una semana, «02-11», a partir de «2026-11-02». */
export function semana(iso: string): string {
  const [, mes, dia] = iso.split('-')
  return `${dia}-${mes}`
}

/**
 * La proyección como hoja de cálculo para programar la compra a CENABAST: una fila por
 * producto, una columna por semana, el total y la tasa de retorno.
 */
export function filasParaExcel(demanda: DemandaProyectada): Celda[][] {
  const encabezado: Celda[] = ['Producto', 'GTIN', ...demanda.semanas.map((s) => `Semana del ${semana(s)}`), 'Total', 'Tasa de retorno']
  return [
    encabezado,
    ...demanda.productos.map((p): Celda[] => [
      p.nombre,
      p.gtin,
      ...p.unidades,
      p.unidades.reduce((a, b) => a + b, 0),
      { porcentaje: p.tasaDeRetorno },
    ]),
  ]
}
