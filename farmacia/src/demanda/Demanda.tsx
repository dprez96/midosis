import { useEffect, useId, useState } from 'react'
import type { ApiDeDemanda, DemandaProyectada } from '../api/cliente'
import {
  csv,
  indicadores,
  porcentaje,
  requierenAtencion,
  semana,
  TASA_MINIMA,
  totalesPorSemana,
} from './indicadores'

interface Props {
  api: ApiDeDemanda
}

type Carga = { tipo: 'cargando' } | { tipo: 'lista'; demanda: DemandaProyectada } | { tipo: 'fallo'; mensaje: string }

/**
 * La demanda proyectada de retiros (HU-27, RF-B-08), para programar la compra a CENABAST: por
 * producto y por semana, las próximas 12 semanas, con la tasa de retorno aplicada y el supuesto
 * declarado. Abajo, lo proyectado para las últimas 4 semanas frente a lo retirado.
 */
export function Demanda({ api }: Props) {
  const [carga, setCarga] = useState<Carga>({ tipo: 'cargando' })

  useEffect(() => {
    let vigente = true
    api.demanda().then(
      (demanda) => {
        if (vigente) setCarga({ tipo: 'lista', demanda })
      },
      (error: unknown) => {
        if (vigente) {
          setCarga({ tipo: 'fallo', mensaje: error instanceof Error ? error.message : 'No se pudo calcular la demanda.' })
        }
      },
    )
    return () => {
      vigente = false
    }
  }, [api])

  return (
    <section className="tarjeta" aria-labelledby="titulo-demanda">
      <h1 id="titulo-demanda">Demanda proyectada</h1>
      <p className="secundario">
        Unidades que se estima retirarán los pacientes en las próximas 12 semanas, según los tratamientos en curso.
      </p>
      {carga.tipo === 'cargando' && <p className="secundario">Calculando la demanda…</p>}
      {carga.tipo === 'fallo' && (
        <p className="aviso aviso-error" role="alert">
          {carga.mensaje}
        </p>
      )}
      {carga.tipo === 'lista' && carga.demanda.productos.length > 0 && <Panel demanda={carga.demanda} />}
      {carga.tipo === 'lista' && <Tablas demanda={carga.demanda} />}
    </section>
  )
}

/**
 * El panel de la demanda: cuatro indicadores, el gráfico de unidades por semana con filtro por
 * producto, lo que pide atención y la descarga para programar la compra. Las tablas de abajo
 * tienen las mismas cifras, para quien no ve el gráfico.
 */
function Panel({ demanda }: { demanda: DemandaProyectada }) {
  const [gtin, setGtin] = useState<string | null>(null)
  const idFiltro = useId()
  const k = indicadores(demanda)
  const atencion = requierenAtencion(demanda)
  const elegido = demanda.productos.find((p) => p.gtin === gtin)

  function descargar() {
    const url = URL.createObjectURL(new Blob([csv(demanda)], { type: 'text/csv;charset=utf-8' }))
    const enlace = document.createElement('a')
    enlace.href = url
    enlace.download = `demanda-proyectada-${demanda.semanas[0] ?? 'semanas'}.csv`
    enlace.click()
    URL.revokeObjectURL(url)
  }

  return (
    <div className="panel-demanda">
      <ul className="indicadores" aria-label="Indicadores de la demanda">
        <Indicador titulo="Próximas 4 semanas" valor={`${k.proximas4} unidades`} detalle="Lo que hay que tener para el próximo pedido." />
        <Indicador
          titulo="Semana de mayor demanda"
          valor={k.pico ? `Semana del ${semana(k.pico.semana)}` : 'Sin retiros'}
          detalle={k.pico ? `${k.pico.unidades} unidades.` : 'No hay retiros proyectados.'}
        />
        <Indicador
          titulo={`Productos con retorno bajo ${porcentaje(TASA_MINIMA)}`}
          valor={String(k.tasaBaja)}
          detalle={k.tasaBaja === 0 ? 'Todos sobre la meta del KPI-05.' : 'Posible abandono: revíselos abajo.'}
          alerta={k.tasaBaja > 0}
        />
        <Indicador
          titulo="Error de la proyección"
          valor={k.error === null ? 'Sin datos' : porcentaje(k.error)}
          detalle="En las últimas 4 semanas: cuánto confiar en la cifra."
        />
      </ul>

      <div className="fila filtros-demanda">
        <label htmlFor={idFiltro}>Producto</label>
        <select id={idFiltro} value={gtin ?? ''} onChange={(e) => setGtin(e.target.value === '' ? null : e.target.value)}>
          <option value="">Todos los productos</option>
          {demanda.productos.map((p) => (
            <option key={p.gtin} value={p.gtin}>
              {p.nombre}
            </option>
          ))}
        </select>
        <button type="button" onClick={descargar}>
          Descargar CSV para la compra
        </button>
      </div>

      <GraficoSemanal
        titulo={`Unidades por semana, ${elegido ? elegido.nombre : 'todos los productos'}`}
        semanas={demanda.semanas}
        totales={totalesPorSemana(demanda, gtin)}
      />

      <section aria-labelledby="titulo-atencion">
        <h2 id="titulo-atencion">Requiere atención</h2>
        {atencion.length === 0 ? (
          <p className="secundario">Ningún producto tiene retorno bajo la meta ni desviaciones mayores a 20 %.</p>
        ) : (
          <ul className="lista-atencion">
            {atencion.map(({ producto, motivos }) => (
              <li key={producto.gtin}>
                <span className="etiqueta etiqueta-advertencia" aria-hidden="true">
                  ⚠
                </span>{' '}
                <strong>{producto.nombre}</strong>
                <ul>
                  {motivos.map((m) => (
                    <li key={m}>{m}</li>
                  ))}
                </ul>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  )
}

function Indicador({ titulo, valor, detalle, alerta = false }: { titulo: string; valor: string; detalle: string; alerta?: boolean }) {
  return (
    <li className={alerta ? 'indicador indicador-alerta' : 'indicador'}>
      <span className="indicador-titulo">{titulo}</span>
      <span className="indicador-valor">{valor}</span>
      <span className="secundario">{detalle}</span>
    </li>
  )
}

const ANCHO = 720
const ALTO = 240
const MARGEN = { arriba: 24, derecha: 8, abajo: 28, izquierda: 40 }

/** El máximo del eje, redondeado hacia arriba a 1, 2 o 5 por una potencia de 10. */
function techo(maximo: number): number {
  if (maximo <= 0) return 1
  const potencia = 10 ** Math.floor(Math.log10(maximo))
  return ([1, 2, 5, 10].map((m) => m * potencia).find((v) => v >= maximo) ?? maximo)
}

/**
 * Barras de una sola serie: no necesita leyenda. Se rotula solo la semana más alta; el resto
 * se lee al pasar el puntero o al recorrer las barras con el teclado.
 */
function GraficoSemanal({ titulo, semanas, totales }: { titulo: string; semanas: string[]; totales: number[] }) {
  const [activa, setActiva] = useState<number | null>(null)
  const idTitulo = useId()
  const alto = ALTO - MARGEN.arriba - MARGEN.abajo
  const ancho = ANCHO - MARGEN.izquierda - MARGEN.derecha
  const max = techo(Math.max(0, ...totales))
  const paso = ancho / Math.max(1, semanas.length)
  const barra = Math.max(4, paso - 2)
  const y = (v: number) => MARGEN.arriba + alto - (v / max) * alto
  const pico = totales.indexOf(Math.max(...totales))

  return (
    <figure className="grafico-demanda">
      <figcaption id={idTitulo}>{titulo}</figcaption>
      <div className="grafico-lienzo">
        <svg viewBox={`0 0 ${ANCHO} ${ALTO}`} role="img" aria-labelledby={idTitulo} onMouseLeave={() => setActiva(null)}>
          {[0, max / 2, max].map((v) => (
            <g key={v}>
              <line x1={MARGEN.izquierda} x2={ANCHO - MARGEN.derecha} y1={y(v)} y2={y(v)} className="grafico-grilla" />
              <text x={MARGEN.izquierda - 6} y={y(v)} className="grafico-eje" textAnchor="end" dominantBaseline="middle">
                {Math.round(v)}
              </text>
            </g>
          ))}
          {semanas.map((s, i) => {
            const v = totales[i] ?? 0
            const x = MARGEN.izquierda + i * paso + (paso - barra) / 2
            const h = Math.max(0, MARGEN.arriba + alto - y(v))
            const r = Math.min(4, barra / 2, h)
            return (
              <g
                key={s}
                tabIndex={0}
                role="graphics-symbol"
                aria-label={`Semana del ${semana(s)}: ${v} unidades`}
                onMouseEnter={() => setActiva(i)}
                onFocus={() => setActiva(i)}
                onBlur={() => setActiva(null)}
                className="grafico-barra"
              >
                {/* Zona sensible más grande que la barra, todo el alto de la columna. */}
                <rect x={MARGEN.izquierda + i * paso} y={MARGEN.arriba} width={paso} height={alto} fill="transparent" />
                {h > 0 && (
                  <path
                    d={`M${x},${y(0)} V${y(v) + r} Q${x},${y(v)} ${x + r},${y(v)} H${x + barra - r} Q${x + barra},${y(v)} ${x + barra},${y(v) + r} V${y(0)} Z`}
                    className={activa === i ? 'grafico-relleno grafico-relleno-activo' : 'grafico-relleno'}
                  />
                )}
                <text x={MARGEN.izquierda + i * paso + paso / 2} y={ALTO - 8} className="grafico-eje" textAnchor="middle">
                  {semana(s)}
                </text>
                {i === pico && v > 0 && activa === null && (
                  <text x={x + barra / 2} y={y(v) - 6} className="grafico-valor" textAnchor="middle">
                    {v}
                  </text>
                )}
              </g>
            )
          })}
        </svg>
        {activa !== null && (
          <div
            className="grafico-tooltip"
            role="status"
            style={{ left: `${((MARGEN.izquierda + activa * paso + paso / 2) / ANCHO) * 100}%` }}
          >
            <strong>Semana del {semana(semanas[activa] ?? '')}</strong>
            <span>{totales[activa] ?? 0} unidades</span>
          </div>
        )}
      </div>
    </figure>
  )
}

function Tablas({ demanda }: { demanda: DemandaProyectada }) {
  if (demanda.productos.length === 0) {
    return <p className="secundario">No hay retiros proyectados: todavía no hay tratamientos en curso que deban renovarse.</p>
  }
  return (
    <>
      <div className="tabla-con-desplazamiento">
        <table className="tabla">
          <caption>Unidades por semana (desde el lunes indicado)</caption>
          <thead>
            <tr>
              <th scope="col">Producto</th>
              {demanda.semanas.map((s) => (
                <th scope="col" key={s}>
                  {semana(s)}
                </th>
              ))}
              <th scope="col">Total</th>
              <th scope="col">Tasa de retorno</th>
            </tr>
          </thead>
          <tbody>
            {demanda.productos.map((p) => (
              <tr key={p.gtin}>
                <th scope="row">{p.nombre}</th>
                {p.unidades.map((u, i) => (
                  <td key={demanda.semanas[i]}>{u || ''}</td>
                ))}
                <td>{p.unidades.reduce((a, b) => a + b, 0)}</td>
                <td>{porcentaje(p.tasaDeRetorno)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <p className="secundario">
        <strong>Supuesto aplicado:</strong> {demanda.supuesto}
      </p>
      {demanda.desviacion.length > 0 && (
        <div className="tabla-con-desplazamiento">
          <table className="tabla">
            <caption>Últimas 4 semanas: proyectado frente a retirado</caption>
            <thead>
              <tr>
                <th scope="col">Semana</th>
                <th scope="col">Producto</th>
                <th scope="col">Proyectado</th>
                <th scope="col">Retirado</th>
                <th scope="col">Desviación</th>
              </tr>
            </thead>
            <tbody>
              {demanda.desviacion.map((d) => (
                <tr key={`${d.semana}-${d.gtin}`}>
                  <td>{semana(d.semana)}</td>
                  <th scope="row">{d.nombre}</th>
                  <td>{d.proyectado}</td>
                  <td>{d.real}</td>
                  <td>{d.real - d.proyectado > 0 ? `+${d.real - d.proyectado}` : d.real - d.proyectado}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  )
}
