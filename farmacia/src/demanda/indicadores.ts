import type { DemandaProyectada } from '../api/cliente'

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
  /**
   * Cuánto se equivocó la proyección en las últimas 4 semanas: la suma de las diferencias, sin
   * signo, sobre lo proyectado. Null si no hay nada que comparar.
   */
  error: number | null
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
  const proyectado = demanda.desviacion.reduce((a, d) => a + d.proyectado, 0)
  const diferencias = demanda.desviacion.reduce((a, d) => a + Math.abs(d.real - d.proyectado), 0)
  return {
    proximas4,
    pico,
    tasaBaja: demanda.productos.filter((p) => p.tasaDeRetorno < TASA_MINIMA).length,
    error: proyectado > 0 ? diferencias / proyectado : null,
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
 * La proyección en CSV para armar la programación de compra a CENABAST: una fila por producto,
 * una columna por semana. Separado por punto y coma y con BOM, para que Excel en español lo abra
 * en columnas y con tildes.
 */
export function csv(demanda: DemandaProyectada): string {
  const campo = (t: string) => (/[;"\n]/.test(t) ? `"${t.replaceAll('"', '""')}"` : t)
  const encabezado = ['Producto', 'GTIN', ...demanda.semanas.map((s) => `Semana del ${s}`), 'Total', 'Tasa de retorno']
  const filas = demanda.productos.map((p) => [
    p.nombre,
    p.gtin,
    ...p.unidades.map(String),
    String(p.unidades.reduce((a, b) => a + b, 0)),
    String(Math.round(p.tasaDeRetorno * 100)).concat(' %'),
  ])
  return '﻿' + [encabezado, ...filas].map((f) => f.map(campo).join(';')).join('\r\n') + '\r\n'
}
