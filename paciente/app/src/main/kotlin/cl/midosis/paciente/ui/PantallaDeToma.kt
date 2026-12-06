package cl.midosis.paciente.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.midosis.paciente.ajustes.AlmacenDeModoSimple
import cl.midosis.paciente.alarmas.ReceptorDeAlarma
import cl.midosis.paciente.alarmas.ReceptorDeRespuesta
import cl.midosis.paciente.alarmas.Respuesta
import cl.midosis.paciente.perfiles.AlmacenDePerfiles
import cl.midosis.paciente.perfiles.Perfil
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * La toma a pantalla completa (HU-16): aparece sola cuando suena la alarma, también con el
 * teléfono bloqueado, con botones grandes para contestar sin tener que desplegar la
 * notificación. Contestar anota la respuesta, apaga el aviso y cierra la pantalla.
 *
 * Salir sin contestar no cuenta como respuesta: el recordatorio se repite a los 10 y a los
 * 25 minutos.
 */
class PantallaDeToma : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(ReceptorDeAlarma.EXTRA_ID, 0)
        val programada = intent.getLongExtra(ReceptorDeAlarma.EXTRA_PROGRAMADA, 0)
        val lineas = intent.getStringArrayExtra(ReceptorDeAlarma.EXTRA_LINEAS)?.toList().orEmpty()
        val perfil = intent.getStringExtra(ReceptorDeAlarma.EXTRA_PERFIL).orEmpty()
        val delPerfil = runCatching { AlmacenDePerfiles(this).paraAviso(perfil) }.getOrNull()
        val simple = AlmacenDeModoSimple(this).activo()

        // La franja del encabezado es petróleo: los íconos de la barra de estado, en blanco.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        setContent {
            TemaMiDosis(simple) {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize()) {
                        EncabezadoMiDosis()
                        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {
                            Toma(programada, lineas, delPerfil) { respuesta ->
                                ReceptorDeRespuesta.responder(this@PantallaDeToma, id, programada, lineas, respuesta, perfil)
                                finish()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Toma(programada: Long, lineas: List<String>, perfil: Perfil?, alResponder: (Respuesta) -> Unit) {
    Column(
        Modifier.safeDrawingPadding().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Con varios perfiles, primero para quién es (RN-23).
        perfil?.let { MarcaDePerfil(it, grande = true) }
        Text(
            if (lineas.size > 1) "Hora de tus medicamentos" else "Hora de tu medicamento",
            // En el modo simple toda la letra crece; el título un poco menos, para que los
            // medicamentos y los botones quepan sin desplazar la pantalla (HU-23).
            style = if (LocalModoSimple.current) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            "Programada para las ${Instant.ofEpochMilli(programada).atZone(ZoneId.systemDefault()).format(HORA)}",
            style = MaterialTheme.typography.titleMedium,
        )
        TarjetaConFranja {
            lineas.forEach { NombreDeMedicamento(it, grande = true) }
        }
        Button(onClick = { alResponder(Respuesta.TOMADA) }, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
            Text("Tomé", style = MaterialTheme.typography.titleLarge)
        }
        OutlinedButton(onClick = { alResponder(Respuesta.POSPUESTA) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text("Recuérdame en 10 minutos")
        }
        OutlinedButton(onClick = { alResponder(Respuesta.OMITIDA) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text("No la tomaré")
        }
        Text(LEYENDA, style = MaterialTheme.typography.bodySmall)
    }
}

private val HORA = DateTimeFormatter.ofPattern("HH:mm")
