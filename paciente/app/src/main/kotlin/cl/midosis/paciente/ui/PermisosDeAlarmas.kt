package cl.midosis.paciente.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import cl.midosis.paciente.R
import cl.midosis.paciente.alarmas.Agenda
import cl.midosis.paciente.alarmas.AlmacenDelPlan
import cl.midosis.paciente.alarmas.Diagnostico
import cl.midosis.paciente.alarmas.ProgramadorDeAlarmas
import cl.midosis.paciente.perfiles.AlmacenDePerfiles
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Lo que el teléfono puede usar para impedir que suenen las alarmas (HU-24, CU-P-03 flujo 5a):
 * cada cosa se explica en lenguaje llano, con el atajo directo a su ajuste. Las alarmas quedan
 * guardadas y se programan apenas se conceden los permisos.
 */
@Composable
fun PermisosDeAlarmas(alListo: () -> Unit) {
    val contexto = LocalContext.current
    var d by remember { mutableStateOf(Diagnostico.del(contexto)) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { d = Diagnostico.del(contexto) }

    // Al volver de Ajustes, algo puede haber cambiado.
    LifecycleResumeEffect(Unit) {
        d = Diagnostico.del(contexto)
        onPauseOrDispose { }
    }

    Column(
        Modifier.safeDrawingPadding().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TituloDePantalla(d.titulo)
        Text(d.explicacion)
        if (!d.notificaciones) {
            Ajuste("Sin este permiso la alarma no se ve ni suena.", "Permitir notificaciones") {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (!d.alarmasExactas) {
            Ajuste("Sin este permiso las alarmas pueden sonar tarde o no sonar.", "Abrir el ajuste de alarmas") {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    contexto.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${contexto.packageName}")),
                    )
                }
            }
        }
        if (!d.fueraDelAhorroDeBateria) {
            Ajuste(
                "El ahorro de batería puede retrasar las alarmas. Toca el botón y elige «Permitir».",
                "Quitar MiDosis del ahorro de batería",
            ) {
                // El diálogo directo de Android: un solo toque. Si el teléfono no lo trae, se
                // abre la lista general, donde hay que buscar MiDosis.
                try {
                    contexto.startActivity(
                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${contexto.packageName}")),
                    )
                } catch (e: ActivityNotFoundException) {
                    contexto.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            }
        }
        d.consejoDelFabricante?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (d.alarmasGarantizadas) {
            Button(onClick = alListo, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Listo") }
        } else {
            OutlinedButton(onClick = alListo, modifier = Modifier.fillMaxWidth()) { Text("Seguir sin alarmas por ahora") }
        }
    }
}

@Composable
private fun Ajuste(explicacion: String, accion: String, alPedir: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(explicacion)
            Button(onClick = alPedir) { Text(accion) }
        }
    }
}

/**
 * La próxima toma programada (CU-P-03, paso 7), con qué medicamentos y para quién, o el aviso
 * visible y persistente de «alarmas no garantizadas» si falta un permiso (HU-24). Se vuelve a
 * leer al volver al frente y cada vez que cambia [versionDelPlan], por ejemplo cuando el
 * paciente desactiva las alarmas de un tratamiento corregido (HU-33).
 */
@Composable
fun ProximaToma(versionDelPlan: Int, alRevisar: () -> Unit, alVerCalendario: () -> Unit) {
    val contexto = LocalContext.current
    val programador = remember { ProgramadorDeAlarmas(contexto) }
    val almacen = remember { AlmacenDelPlan(contexto) }
    val perfiles = remember { AlmacenDePerfiles(contexto) }
    var proxima by remember(versionDelPlan) { mutableStateOf(programador.proxima()) }
    var avisos by remember(versionDelPlan) { mutableStateOf(Agenda.proxima(almacen.leer(), LocalDateTime.now())) }
    var d by remember { mutableStateOf(Diagnostico.del(contexto)) }
    LifecycleResumeEffect(Unit) {
        proxima = programador.proxima()
        avisos = Agenda.proxima(almacen.leer(), LocalDateTime.now())
        d = Diagnostico.del(contexto)
        onPauseOrDispose { }
    }
    if (!d.alarmasGarantizadas) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Alarmas no garantizadas", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                Text("Falta un permiso para que suenen. Tus tratamientos siguen guardados.")
                Button(onClick = alRevisar) { Text("Revisar los permisos") }
            }
        }
        return
    }
    // La hora sale del plan guardado, que también dice qué se toma; si no estuviera, la del sistema.
    val momento = avisos.firstOrNull()?.momento
        ?: proxima?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault()) }
        ?: return
    val conPerfiles = remember { perfiles.leer() }.takeIf { it.size > 1 }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.semantics(mergeDescendants = true) { },
            ) {
                IconoEnCirculo(R.drawable.ic_reloj)
                Column {
                    Text("Próxima toma", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(
                        "${diaRelativo(momento.toLocalDate())}, ${momento.format(HORA_DE_TOMA)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            avisos.forEach { aviso ->
                conPerfiles?.firstOrNull { it.id == aviso.perfil }?.let { MarcaDePerfil(it) }
                aviso.lineas.forEach { LineaDeToma(it, color = MaterialTheme.colorScheme.onSecondaryContainer) }
            }
            OutlinedButton(onClick = alVerCalendario, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Ver el calendario de tomas")
            }
        }
    }
}

/** «Metformina 850 mg» en negrita y la dosis debajo: lo que el paciente busca primero es qué tomar. */
@Composable
internal fun LineaDeToma(linea: String, color: Color = Color.Unspecified) {
    val (medicamento, dosis) = Agenda.medicamentoYDosis(linea)
    Column(Modifier.semantics(mergeDescendants = true) { }) {
        Text(medicamento, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = color)
        dosis?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = color) }
    }
}

/** «Hoy», «Mañana» o el día con su fecha: «viernes 12-12». */
internal fun diaRelativo(fecha: LocalDate, hoy: LocalDate = LocalDate.now()): String = when (fecha) {
    hoy -> "Hoy"
    hoy.plusDays(1) -> "Mañana"
    else -> fecha.format(DIA_Y_FECHA)
}

internal val HORA_DE_TOMA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val DIA_Y_FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE dd-MM", Locale.forLanguageTag("es-CL"))

internal fun notificacionesPermitidas(contexto: android.content.Context): Boolean = Diagnostico.del(contexto).notificaciones
