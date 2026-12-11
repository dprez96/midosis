/**
 * Un libro de Excel (.xlsx) mínimo, sin dependencias: una hoja con encabezado en negrita y
 * celdas de texto, número o porcentaje. El .xlsx es un ZIP de XML; aquí va sin comprimir
 * (método «stored»), que Excel abre igual.
 */

export type Celda = string | number | { porcentaje: number }

export const TIPO_XLSX = 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'

const escapar = (t: string) =>
  t.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;').replaceAll('"', '&quot;')

/** «A», «B», …, «Z», «AA»: la letra de la columna [i], contada desde 0. */
function columna(i: number): string {
  let n = i + 1
  let letras = ''
  while (n > 0) {
    letras = String.fromCharCode(65 + ((n - 1) % 26)) + letras
    n = Math.floor((n - 1) / 26)
  }
  return letras
}

function hoja(filas: Celda[][]): string {
  const xml = filas
    .map((fila, f) => {
      const celdas = fila
        .map((c, i) => {
          const ref = `${columna(i)}${f + 1}`
          if (typeof c === 'number') return `<c r="${ref}"${f === 0 ? ' s="1"' : ''}><v>${c}</v></c>`
          if (typeof c === 'object') return `<c r="${ref}" s="2"><v>${c.porcentaje}</v></c>`
          return `<c r="${ref}" t="inlineStr"${f === 0 ? ' s="1"' : ''}><is><t>${escapar(c)}</t></is></c>`
        })
        .join('')
      return `<row r="${f + 1}">${celdas}</row>`
    })
    .join('')
  return (
    '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
    '<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">' +
    '<cols><col min="1" max="1" width="32" customWidth="1"/></cols>' +
    `<sheetData>${xml}</sheetData></worksheet>`
  )
}

const PARTES = (nombreHoja: string, filas: Celda[][]): [string, string][] => [
  [
    '[Content_Types].xml',
    '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
      '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">' +
      '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>' +
      '<Default Extension="xml" ContentType="application/xml"/>' +
      '<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>' +
      '<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>' +
      '<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>' +
      '</Types>',
  ],
  [
    '_rels/.rels',
    '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
      '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">' +
      '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>' +
      '</Relationships>',
  ],
  [
    'xl/workbook.xml',
    '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
      '<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">' +
      `<sheets><sheet name="${escapar(nombreHoja)}" sheetId="1" r:id="rId1"/></sheets></workbook>`,
  ],
  [
    'xl/_rels/workbook.xml.rels',
    '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
      '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">' +
      '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>' +
      '<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>' +
      '</Relationships>',
  ],
  [
    'xl/styles.xml',
    '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
      '<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">' +
      '<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>' +
      '<fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>' +
      '<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>' +
      '<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>' +
      '<cellXfs count="3"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>' +
      '<xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>' +
      '<xf numFmtId="9" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/></cellXfs>' +
      '<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>' +
      '</styleSheet>',
  ],
  ['xl/worksheets/sheet1.xml', hoja(filas)],
]

const TABLA_CRC = Array.from({ length: 256 }, (_, n) => {
  let c = n
  for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
  return c >>> 0
})

function crc32(datos: Uint8Array): number {
  let c = 0xffffffff
  for (const b of datos) c = (TABLA_CRC[(c ^ b) & 0xff] ?? 0) ^ (c >>> 8)
  return (c ^ 0xffffffff) >>> 0
}

/** Un ZIP sin compresión con los [archivos] dados. */
function zip(archivos: [string, string][]): Uint8Array<ArrayBuffer> {
  const codificador = new TextEncoder()
  const locales: Uint8Array[] = []
  const centrales: Uint8Array[] = []
  let desplazamiento = 0
  for (const [nombre, texto] of archivos) {
    const n = codificador.encode(nombre)
    const d = codificador.encode(texto)
    const crc = crc32(d)
    const local = new DataView(new ArrayBuffer(30))
    local.setUint32(0, 0x04034b50, true)
    local.setUint16(4, 20, true)
    local.setUint16(6, 0x0800, true) // nombres en UTF-8
    local.setUint32(14, crc, true)
    local.setUint32(18, d.length, true)
    local.setUint32(22, d.length, true)
    local.setUint16(26, n.length, true)
    const central = new DataView(new ArrayBuffer(46))
    central.setUint32(0, 0x02014b50, true)
    central.setUint16(4, 20, true)
    central.setUint16(6, 20, true)
    central.setUint16(8, 0x0800, true)
    central.setUint32(16, crc, true)
    central.setUint32(20, d.length, true)
    central.setUint32(24, d.length, true)
    central.setUint16(28, n.length, true)
    central.setUint32(42, desplazamiento, true)
    locales.push(new Uint8Array(local.buffer), n, d)
    centrales.push(new Uint8Array(central.buffer), n)
    desplazamiento += 30 + n.length + d.length
  }
  const tamanoCentral = centrales.reduce((a, b) => a + b.length, 0)
  const fin = new DataView(new ArrayBuffer(22))
  fin.setUint32(0, 0x06054b50, true)
  fin.setUint16(8, archivos.length, true)
  fin.setUint16(10, archivos.length, true)
  fin.setUint32(12, tamanoCentral, true)
  fin.setUint32(16, desplazamiento, true)
  const partes = [...locales, ...centrales, new Uint8Array(fin.buffer)]
  const salida = new Uint8Array(new ArrayBuffer(partes.reduce((a, b) => a + b.length, 0)))
  let i = 0
  for (const p of partes) {
    salida.set(p, i)
    i += p.length
  }
  return salida
}

/** El .xlsx con una hoja llamada [nombreHoja]; la primera fila es el encabezado. */
export function libroDeExcel(nombreHoja: string, filas: Celda[][]): Uint8Array<ArrayBuffer> {
  return zip(PARTES(nombreHoja, filas))
}
