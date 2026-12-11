package cl.midosis.paciente.alarmas

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import cl.midosis.paciente.BuildConfig
import cl.midosis.paciente.R
import cl.midosis.paciente.codigo.ClienteDeEstado
import cl.midosis.paciente.perfiles.AlmacenDePerfiles
import cl.midosis.paciente.tratamiento.AlmacenDeEstados
import cl.midosis.paciente.tratamiento.AlmacenDeTratamientos
import cl.midosis.paciente.tratamiento.NovedadesDeEstado
import cl.midosis.paciente.ui.PantallaPrincipal
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Revisa cada cierto tiempo, con la aplicación cerrada, si la farmacia corrigió o revocó un
 * tratamiento del teléfono (HU-33, ADR-019), y lo avisa con una notificación. Es la misma
 * consulta que se hace al abrir la aplicación: solo viajan los jti, sin servicios de Google.
 *
 * Usa JobScheduler, del propio Android: corre solo con red, sobrevive al reinicio y el sistema
 * lo agrupa con otras tareas para cuidar la batería. Por eso no es instantáneo: Android pide
 * al menos 15 minutos entre revisiones y en el ahorro profundo puede atrasarlas.
 */
object RevisionDeCorrecciones {

    const val CANAL = "correcciones"
    private const val TRABAJO = 7301
    private val CADA = TimeUnit.MINUTES.toMillis(15)

    fun crearCanal(contexto: Context) {
        val canal = NotificationChannel(
            CANAL,
            contexto.getString(R.string.canal_correcciones),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = contexto.getString(R.string.canal_correcciones_descripcion) }
        contexto.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    /** Deja programada la revisión, si no lo estaba. Sin dirección de core no hay a quién preguntar. */
    fun programar(contexto: Context) {
        if (BuildConfig.URL_CORE.isBlank()) return
        val planificador = contexto.getSystemService(JobScheduler::class.java)
        if (planificador.getPendingJob(TRABAJO) != null) return
        planificador.schedule(
            JobInfo.Builder(TRABAJO, ComponentName(contexto, ServicioDeRevision::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(CADA)
                .setPersisted(true)
                .build(),
        )
    }

    fun cancelar(contexto: Context) {
        contexto.getSystemService(JobScheduler::class.java).cancel(TRABAJO)
    }

    /** Consulta, anota lo nuevo y lo avisa. Bloquea el hilo: llamarlo fuera del principal. */
    internal fun revisar(contexto: Context) {
        val tratamientos = AlmacenDeTratamientos(contexto).leer()
        if (tratamientos.isEmpty()) {
            cancelar(contexto)
            return
        }
        val consultados = ClienteDeEstado(BuildConfig.URL_CORE).consultar(tratamientos.map { it.carga.id }) ?: return
        val estados = AlmacenDeEstados(contexto)
        val perfiles = AlmacenDePerfiles(contexto).leer()
        val apodos = if (perfiles.size > 1) perfiles.associate { it.id to it.apodo } else emptyMap()
        val novedades = NovedadesDeEstado.calcular(estados.leer(), consultados, tratamientos, apodos)
        estados.actualizar(consultados)
        novedades.forEach { n ->
            val id = n.id.hashCode()
            val notificacion = NotificationCompat.Builder(contexto, CANAL)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(n.titulo)
                .setContentText(n.texto)
                .setStyle(NotificationCompat.BigTextStyle().bigText(n.texto))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setContentIntent(
                    PendingIntent.getActivity(
                        contexto,
                        id,
                        Intent(contexto, PantallaPrincipal::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
                .build()
            try {
                NotificationManagerCompat.from(contexto).notify(id, notificacion)
            } catch (e: SecurityException) {
                // Sin permiso de notificaciones: el aviso aparece igual al abrir la aplicación.
            }
        }
    }
}

/** El servicio que Android despierta para la revisión. La red va en otro hilo. */
class ServicioDeRevision : JobService() {
    override fun onStartJob(parametros: JobParameters): Boolean {
        thread(name = "revision-de-correcciones") {
            try {
                RevisionDeCorrecciones.revisar(applicationContext)
            } finally {
                jobFinished(parametros, false)
            }
        }
        return true
    }

    override fun onStopJob(parametros: JobParameters): Boolean = true
}
