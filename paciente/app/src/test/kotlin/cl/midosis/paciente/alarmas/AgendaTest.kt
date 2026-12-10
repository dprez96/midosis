package cl.midosis.paciente.alarmas

import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AgendaTest {

    private val ahora = LocalDateTime.of(2026, 12, 10, 9, 30)

    private fun aviso(momento: LocalDateTime, vararg lineas: String, perfil: String = "") =
        SolicitudDeAlarma(PlanDeAlarmas.identificador(momento), momento, lineas.toList(), perfil)

    private val plan = listOf(
        aviso(ahora.minusHours(1), "Losartán 50 mg · 1 comprimido"),
        aviso(ahora.withHour(20).withMinute(0), "Metformina 850 mg · 1 comprimido", "Losartán 50 mg · 1 comprimido"),
        aviso(ahora.withHour(13).withMinute(0), "Metformina 850 mg · 1 comprimido"),
        aviso(ahora.withHour(13).withMinute(0), "Paracetamol 500 mg · 1 comprimido", perfil = "MAMA00000001"),
        aviso(ahora.plusDays(2).withHour(8).withMinute(0), "Omeprazol 20 mg · 1 cápsula"),
    )

    @Test
    fun `la próxima toma dice qué medicamentos son, también de otros perfiles a la misma hora`() {
        val proxima = Agenda.proxima(plan, ahora)
        assertEquals(2, proxima.size)
        assertTrue(proxima.all { it.momento == ahora.withHour(13).withMinute(0) })
        assertEquals(setOf("", "MAMA00000001"), proxima.map { it.perfil }.toSet())
    }

    @Test
    fun `sin tomas por delante no hay próxima`() {
        assertEquals(emptyList(), Agenda.proxima(plan, ahora.plusDays(3)))
    }

    @Test
    fun `el calendario muestra cada día en orden, también los días sin tomas`() {
        val dias = Agenda.porDia(plan, ahora.toLocalDate(), 4)
        assertEquals(List(4) { LocalDate.of(2026, 12, 10 + it) }, dias.keys.toList())
        assertEquals(listOf(8, 13, 13, 20), dias.getValue(LocalDate.of(2026, 12, 10)).map { it.momento.hour })
        assertEquals(emptyList(), dias.getValue(LocalDate.of(2026, 12, 11)))
        assertEquals(1, dias.getValue(LocalDate.of(2026, 12, 12)).size)
    }

    @Test
    fun `separa el medicamento de la dosis`() {
        assertEquals("Losartán 50 mg" to "1 comprimido", Agenda.medicamentoYDosis("Losartán 50 mg · 1 comprimido"))
        assertEquals("Sin dosis" to null, Agenda.medicamentoYDosis("Sin dosis"))
    }
}
