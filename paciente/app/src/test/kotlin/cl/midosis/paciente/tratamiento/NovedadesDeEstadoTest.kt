package cl.midosis.paciente.tratamiento

import cl.midosis.credencial.Carga
import cl.midosis.credencial.Producto
import cl.midosis.credencial.Via
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NovedadesDeEstadoTest {

    private fun producto(etiqueta: String) = Producto(
        gtin = "7802250012344", etiqueta = etiqueta, principioActivo = etiqueta, dosis = "1 comprimido", intervalo = "PT12H",
        duracionIndicadaDias = 30, dosisEntregadas = 20, coberturaDias = 0, via = Via.ORAL, observaciones = emptyList(),
    )

    private fun tratamiento(id: String, etiqueta: String, perfil: String = "") = TratamientoGuardado(
        carga = Carga("13123", "CL-FP-13123-01", id, 0, 72 * 3600, listOf(producto(etiqueta))),
        cargadoEn = 0,
        kid = "prueba-1",
        perfil = perfil,
    )

    private val losartan = tratamiento("01M0877000WQNC8FHDYAA6Y83C", "Losartán 50 mg")
    private val metformina = tratamiento("01M0877000WQNC8FHDYAA6Y84D", "Metformina 850 mg", perfil = "mama")

    @Test
    fun `avisa la corrección con suspensión, diciendo de qué medicamento`() {
        val novedades = NovedadesDeEstado.calcular(
            antes = emptyMap(),
            consultados = mapOf(losartan.carga.id to EstadoDeCodigo.Corregido(suspender = true)),
            tratamientos = listOf(losartan),
        )
        assertEquals(
            listOf(
                Novedad(
                    losartan.carga.id,
                    "La farmacia corrigió un tratamiento",
                    "Losartán 50 mg: deja de tomarlo desde ya. Pide en tu farmacia el código nuevo y cárgalo.",
                ),
            ),
            novedades,
        )
    }

    @Test
    fun `con varios perfiles dice de quién es, y avisa también continuar y revocar`() {
        val novedades = NovedadesDeEstado.calcular(
            antes = emptyMap(),
            consultados = mapOf(
                losartan.carga.id to EstadoDeCodigo.Corregido(suspender = false),
                metformina.carga.id to EstadoDeCodigo.Revocado,
            ),
            tratamientos = listOf(losartan, metformina),
            apodos = mapOf("" to "Yo", "mama" to "Mamá"),
        )
        assertEquals(
            listOf(
                "Yo, Losartán 50 mg: sigue tomándolo como hasta ahora hasta que cargues el código nuevo. Pídelo en tu farmacia.",
                "Mamá, Metformina 850 mg: consulta en tu farmacia antes de seguir con este tratamiento.",
            ),
            novedades.map { it.texto },
        )
    }

    @Test
    fun `lo ya anotado, lo vigente y lo desconocido no se vuelven a avisar`() {
        val novedades = NovedadesDeEstado.calcular(
            antes = mapOf(losartan.carga.id to EstadoDeCodigo.Corregido(suspender = true)),
            consultados = mapOf(
                losartan.carga.id to EstadoDeCodigo.Corregido(suspender = true),
                metformina.carga.id to EstadoDeCodigo.Vigente,
                "otro" to EstadoDeCodigo.Revocado,
            ),
            tratamientos = listOf(losartan, metformina),
        )
        assertTrue(novedades.isEmpty())
    }
}
