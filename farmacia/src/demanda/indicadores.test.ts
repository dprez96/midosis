import { describe, expect, it } from 'vitest'
import type { DemandaProyectada } from '../api/cliente'
import { filasParaExcel, indicadores, requierenAtencion, totalesPorSemana } from './indicadores'

const semanas = ['2026-12-07', '2026-12-14', '2026-12-21', '2026-12-28', '2027-01-04']

const demanda: DemandaProyectada = {
  semanas,
  productos: [
    { gtin: '7802250012344', nombre: 'Losartán 50 mg', unidades: [30, 0, 30, 0, 60], tasaDeRetorno: 0.9 },
    { gtin: '7802250012405', nombre: 'Metformina; 850 mg', unidades: [10, 20, 0, 0, 0], tasaDeRetorno: 0.6 },
  ],
  supuesto: '',
  desviacion: [
    { gtin: '7802250012344', nombre: 'Losartán 50 mg', semana: '2026-11-30', proyectado: 30, real: 29 },
    { gtin: '7802250012405', nombre: 'Metformina; 850 mg', semana: '2026-11-30', proyectado: 20, real: 10 },
  ],
}

describe('indicadores de la demanda', () => {
  it('suma las próximas 4 semanas y encuentra la de mayor demanda', () => {
    const k = indicadores(demanda)
    expect(k.proximas4).toBe(90)
    expect(k.pico).toEqual({ semana: '2027-01-04', unidades: 60 })
  })

  it('cuenta los productos bajo la meta de retorno', () => {
    expect(indicadores(demanda).tasaBaja).toBe(1)
  })

  it('filtra los totales por producto', () => {
    expect(totalesPorSemana(demanda)).toEqual([40, 20, 30, 0, 60])
    expect(totalesPorSemana(demanda, '7802250012405')).toEqual([10, 20, 0, 0, 0])
  })

  it('pide atención por retorno bajo o por una desviación mayor a 20 %, no por una pequeña', () => {
    const atencion = requierenAtencion(demanda)
    expect(atencion.map((a) => a.producto.nombre)).toEqual(['Metformina; 850 mg'])
    expect(atencion[0]?.motivos).toEqual([
      'Tasa de retorno de 60 %, bajo la meta de 70 %: posible abandono.',
      'Se retiró un 50 % menos de lo proyectado en las últimas 4 semanas.',
    ])
  })

  it('arma la hoja de Excel con una fila por producto, números como números y la tasa como porcentaje', () => {
    const filas = filasParaExcel(demanda)
    expect(filas[0]).toEqual(['Producto', 'GTIN', 'Semana del 07-12', 'Semana del 14-12', 'Semana del 21-12', 'Semana del 28-12', 'Semana del 04-01', 'Total', 'Tasa de retorno'])
    expect(filas[1]).toEqual(['Losartán 50 mg', '7802250012344', 30, 0, 30, 0, 60, 120, { porcentaje: 0.9 }])
  })
})
