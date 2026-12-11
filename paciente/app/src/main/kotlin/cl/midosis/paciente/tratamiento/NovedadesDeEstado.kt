package cl.midosis.paciente.tratamiento

/** Lo que se le avisa al paciente en una notificación cuando la farmacia cambió un código. */
data class Novedad(val id: String, val titulo: String, val texto: String)

/**
 * Qué códigos cambiaron desde la última consulta a core (HU-33), para avisarlo aunque la
 * aplicación esté cerrada. Solo es novedad lo que no estaba anotado: un código corregido o
 * revocado se avisa una vez.
 */
object NovedadesDeEstado {

    /**
     * [antes] es lo anotado en el teléfono; [consultados], lo que respondió core. [apodos] lleva
     * el apodo de cada perfil cuando hay más de uno, para decir de quién es el tratamiento.
     */
    fun calcular(
        antes: Map<String, EstadoDeCodigo>,
        consultados: Map<String, EstadoDeCodigo>,
        tratamientos: List<TratamientoGuardado>,
        apodos: Map<String, String> = emptyMap(),
    ): List<Novedad> = tratamientos.mapNotNull { t ->
        val id = t.carga.id
        if (antes.containsKey(id)) return@mapNotNull null
        val productos = t.carga.productos.joinToString(", ") { it.etiqueta }
        val de = apodos[t.perfil]?.let { "$it, " }.orEmpty() + productos
        when (val estado = consultados[id]) {
            is EstadoDeCodigo.Corregido -> Novedad(
                id,
                "La farmacia corrigió un tratamiento",
                if (estado.suspender) {
                    "$de: deja de tomarlo desde ya. Pide en tu farmacia el código nuevo y cárgalo."
                } else {
                    "$de: sigue tomándolo como hasta ahora hasta que cargues el código nuevo. Pídelo en tu farmacia."
                },
            )
            EstadoDeCodigo.Revocado -> Novedad(
                id,
                "La farmacia anuló un código",
                "$de: consulta en tu farmacia antes de seguir con este tratamiento.",
            )
            else -> null
        }
    }
}
