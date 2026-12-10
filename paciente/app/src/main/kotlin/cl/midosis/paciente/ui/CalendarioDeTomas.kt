package cl.midosis.paciente.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.midosis.paciente.alarmas.Agenda
import cl.midosis.paciente.alarmas.AlmacenDelPlan
import cl.midosis.paciente.alarmas.SolicitudDeAlarma
import cl.midosis.paciente.perfiles.AlmacenDePerfiles
import cl.midosis.paciente.perfiles.Perfil
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * El calendario de tomas de los próximos días: a qué hora suena cada alarma y qué medicamentos
 * trae, para que el paciente o quien lo cuida vea cómo quedaron sus tratamientos. Se lee del
 * plan de alarmas guardado: muestra exactamente lo que va a sonar.
 */
@Composable
fun CalendarioDeTomas(alVolver: () -> Unit) {
    val contexto = LocalContext.current
    val hoy = remember { LocalDate.now() }
    val ahora = remember { LocalDateTime.now() }
    val dias = remember { Agenda.porDia(AlmacenDelPlan(contexto).leer(), hoy, DIAS) }
    val perfiles = remember { AlmacenDePerfiles(contexto).leer() }.takeIf { it.size > 1 }
    var elegido by remember { mutableStateOf(hoy) }
    val simple = LocalModoSimple.current

    Column(
        modifier = Modifier.safeDrawingPadding().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TituloDePantalla("Calendario de tomas")
        Text("Lo que va a sonar en los próximos $DIAS días. Elige un día para ver sus tomas.")

        // Un botón por día, con cuántas tomas tiene: de un vistazo se ve qué días son más cargados.
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
        ) {
            dias.forEach { (dia, avisos) ->
                val activo = dia == elegido
                val tomas = avisos.sumOf { it.lineas.size }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (activo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (activo) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .widthIn(min = if (simple) 88.dp else 72.dp)
                        .heightIn(min = 72.dp)
                        .selectable(selected = activo, role = Role.Tab) { elegido = dia }
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${diaRelativo(dia, hoy)}, ${cuantas(tomas)}"
                        },
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(encabezado(dia, hoy), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                        Text(dia.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(if (tomas == 0) "—" else tomas.toString(), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        val delDia = dias[elegido].orEmpty()
        Text(
            diaRelativo(elegido, hoy).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        if (delDia.isEmpty()) {
            Text("Este día no tienes tomas programadas.")
        }
        delDia.forEach { aviso -> TomaDelDia(aviso, perfiles, pasada = !aviso.momento.isAfter(ahora)) }

        Text(LEYENDA, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = alVolver, modifier = Modifier.fillMaxWidth().heightIn(min = if (simple) 64.dp else 48.dp)) {
            Text("Volver")
        }
    }
}

/** Una hora del día con sus medicamentos. Las que ya pasaron se ven más tenues. */
@Composable
private fun TomaDelDia(aviso: SolicitudDeAlarma, perfiles: List<Perfil>?, pasada: Boolean) {
    TarjetaConFranja(franja = if (pasada) MaterialTheme.colorScheme.outlineVariant else VERDE_DE_MARCA) {
        Column(Modifier.alpha(if (pasada) 0.6f else 1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                aviso.momento.format(HORA_DE_TOMA) + if (pasada) " · ya pasó" else "",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            perfiles?.firstOrNull { it.id == aviso.perfil }?.let { MarcaDePerfil(it) }
            aviso.lineas.forEach { LineaDeToma(it) }
        }
    }
}

private const val DIAS = 7

private val DIA_CORTO: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", Locale.forLanguageTag("es-CL"))

/** «Hoy», «Mañana» o el día abreviado: «vie.». */
private fun encabezado(dia: LocalDate, hoy: LocalDate): String = when (dia) {
    hoy -> "Hoy"
    hoy.plusDays(1) -> "Mañana"
    else -> dia.format(DIA_CORTO)
}

private fun cuantas(n: Int): String = when (n) {
    0 -> "sin tomas"
    1 -> "1 toma"
    else -> "$n tomas"
}
