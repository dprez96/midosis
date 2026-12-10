import { describe, expect, it } from 'vitest'
import { libroDeExcel } from './excel'

describe('libro de Excel', () => {
  it('es un ZIP con las partes que Excel exige y escapa el texto', () => {
    const libro = libroDeExcel('Demanda', [['Producto', 'Total'], ['Ácido <acetil> & salicílico', 30]])
    const texto = new TextDecoder().decode(libro)
    expect(libro[0]).toBe(0x50) // «PK»
    expect(libro[1]).toBe(0x4b)
    for (const parte of ['[Content_Types].xml', 'xl/workbook.xml', 'xl/worksheets/sheet1.xml', 'xl/styles.xml']) {
      expect(texto).toContain(parte)
    }
    expect(texto).toContain('Ácido &lt;acetil&gt; &amp; salicílico')
    expect(texto).toContain('<c r="B2"><v>30</v></c>')
  })
})
