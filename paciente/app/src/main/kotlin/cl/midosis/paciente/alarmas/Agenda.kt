package cl.midosis.paciente.alarmas

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Las tomas que vienen, leídas del plan de alarmas guardado: la próxima, con qué medicamentos,
 * y el calendario de los días siguientes. El plan ya tiene el medicamento y la dosis de cada
 * aviso, así que no hace falta volver a planificar nada.
 */
object Agenda {

    /**
     * Los avisos del minuto más cercano después de [ahora]. Suelen ser uno; son varios si a esa
     * hora le toca a más de un perfil, porque cada perfil tiene su propio aviso (RN-23).
     */
    fun proxima(plan: List<SolicitudDeAlarma>, ahora: LocalDateTime): List<SolicitudDeAlarma> {
        val futuras = plan.filter { it.momento.isAfter(ahora) && it.lineas.isNotEmpty() }
        val primera = futuras.minOfOrNull { it.momento } ?: return emptyList()
        return futuras.filter { it.momento == primera }
    }

    /**
     * Los avisos desde hoy, día por día, durante [dias] días contando hoy. Hoy incluye también
     * los que ya sonaron mientras sigan en el plan. Un día sin tomas aparece con la lista vacía,
     * para que el calendario no se salte días.
     */
    fun porDia(plan: List<SolicitudDeAlarma>, hoy: LocalDate, dias: Int): Map<LocalDate, List<SolicitudDeAlarma>> {
        val delPlan = plan.filter { it.lineas.isNotEmpty() }.groupBy { it.momento.toLocalDate() }
        return (0 until dias).associate { i ->
            val dia = hoy.plusDays(i.toLong())
            dia to delPlan[dia].orEmpty().sortedWith(compareBy({ it.momento }, { it.perfil }))
        }
    }

    /** Cada línea del aviso es «Producto · dosis»: separa el medicamento de la dosis. */
    fun medicamentoYDosis(linea: String): Pair<String, String?> {
        val corte = linea.lastIndexOf(SEPARADOR)
        return if (corte < 0) linea to null else linea.substring(0, corte) to linea.substring(corte + SEPARADOR.length)
    }

    private const val SEPARADOR = " · "
}
