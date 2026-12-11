package cl.midosis.paciente.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import cl.midosis.credencial.Carga
import cl.midosis.credencial.Lectura
import cl.midosis.motor.rutina.Rutina
import cl.midosis.paciente.BuildConfig
import cl.midosis.paciente.ajustes.AlmacenDeModoSimple
import androidx.compose.material3.Surface
import cl.midosis.paciente.aviso.AlmacenDeAviso
import cl.midosis.paciente.codigo.ClavesEmpaquetadas
import cl.midosis.paciente.codigo.CodigosDeEjemplo
import cl.midosis.paciente.codigo.MensajeDeRechazo
import cl.midosis.paciente.codigo.ClienteDeEstado
import cl.midosis.paciente.rutina.AlmacenDeRutina
import cl.midosis.paciente.rutina.Entrevista
import cl.midosis.paciente.rutina.RutinaGuardada
import cl.midosis.paciente.tratamiento.AlmacenDeTratamientos
import cl.midosis.paciente.tratamiento.TratamientoGuardado
import cl.midosis.paciente.tratamiento.Resumen
import cl.midosis.paciente.alarmas.AvisosDeRetiroEnElTelefono
import cl.midosis.paciente.alarmas.Diagnostico
import cl.midosis.paciente.alarmas.PlanDeAlarmas
import cl.midosis.paciente.alarmas.RevisionDeCorrecciones
import cl.midosis.paciente.alarmas.ProgramadorDeAlarmas
import cl.midosis.paciente.alarmas.TextoDeLocucion
import cl.midosis.paciente.alarmas.AlmacenDelPlan
import cl.midosis.paciente.tratamiento.Planificacion
import cl.midosis.paciente.privacidad.Supresion
import cl.midosis.paciente.tratamiento.RevisionDelPlan
import cl.midosis.paciente.tratamiento.AlmacenDeEstados
import cl.midosis.paciente.tratamiento.Correcciones
import cl.midosis.paciente.tratamiento.EstadoDeCodigo
import cl.midosis.paciente.tratamiento.Continuidad
import cl.midosis.paciente.tratamiento.Continuacion
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import cl.midosis.paciente.perfiles.AlmacenDePerfiles
import cl.midosis.paciente.perfiles.Perfiles
import cl.midosis.paciente.perfiles.Perfil
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontWeight
import cl.midosis.paciente.R
import androidx.compose.ui.text.style.TextAlign

/** Dónde está el paciente dentro de la aplicación. */
private sealed interface Pantalla {
    data object Inicio : Pantalla
    data object Escanear : Pantalla
    data object CodigoCorto : Pantalla
    data class Confirmar(val lectura: Lectura.Aceptado) : Pantalla
    data class Rechazo(val mensaje: MensajeDeRechazo) : Pantalla
    data object YaCargado : Pantalla
    /** La rutina de un perfil: [perfil] vacío es el principal (HU-31). */
    data class Entrevistar(val entrevista: Entrevista, val perfil: String = "") : Pantalla

    data object Perfiles : Pantalla
    data object Pruebas : Pantalla
    data object Permisos : Pantalla
    data object Privacidad : Pantalla

    /** El aviso de uso y responsabilidad: [primeraVez] solo se cierra con «Entiendo, continuar». */
    data class Aviso(val primeraVez: Boolean) : Pantalla
    data object Voz : Pantalla
    data object Borrado : Pantalla

    /** En el modo simple, lo que no es cargar ni ver el tratamiento (HU-23). */
    data object Opciones : Pantalla
    data object Calendario : Pantalla
    data class Revisar(val tratamiento: TratamientoGuardado, val revision: RevisionDelPlan) : Pantalla
}

/**
 * La aplicación del paciente. Se usa sin cuenta (HU-11, RF-M-01): nunca pide nombre, RUT ni
 * correo. Del código se pasa a la confirmación, de ahí a la entrevista de rutina si es el primer
 * tratamiento (HU-13), y a la pantalla principal.
 */
@Composable
fun AppPaciente() {
    val contexto = LocalContext.current
    val tratamientos = remember { AlmacenDeTratamientos(contexto) }
    val rutinas = remember { AlmacenDeRutina(contexto) }
    val lector = remember { ClavesEmpaquetadas.lector(contexto) }

    var lista by remember { mutableStateOf(tratamientos.leer()) }
    var rutina by remember { mutableStateOf(rutinas.leer()) }
    val avisos = remember { AlmacenDeAviso(contexto) }
    var pantalla by remember {
        mutableStateOf<Pantalla>(if (avisos.debeMostrarse()) Pantalla.Aviso(primeraVez = true) else Pantalla.Inicio)
    }
    var porProgramar by remember { mutableStateOf<TratamientoGuardado?>(null) }
    val almacenDePerfiles = remember { AlmacenDePerfiles(contexto) }
    var perfiles by remember { mutableStateOf(almacenDePerfiles.leer()) }
    val modoSimple = remember { AlmacenDeModoSimple(contexto) }
    var simple by remember { mutableStateOf(modoSimple.activo()) }

    fun usarModoSimple(activo: Boolean) {
        modoSimple.guardar(activo)
        simple = activo
        pantalla = Pantalla.Inicio
    }

    /** La rutina de un perfil; la del principal está siempre a mano en [rutina]. */
    fun rutinaDe(perfil: String): RutinaGuardada? = if (perfil.isEmpty()) rutina else AlmacenDeRutina(contexto, perfil).leer()

    /** Los tratamientos del mismo perfil: la continuidad no cruza perfiles (HU-21, HU-31). */
    fun delPerfil(perfil: String) = lista.filter { it.perfil == perfil }
    val programador = remember { ProgramadorDeAlarmas(contexto) }
    val estadosGuardados = remember { AlmacenDeEstados(contexto) }
    var estados by remember { mutableStateOf(estadosGuardados.leer()) }
    // Sube cada vez que se quitan tomas del plan desde la pantalla de inicio, para que la próxima
    // toma se vuelva a leer sin esperar a que la aplicación vuelva al frente.
    var versionDelPlan by remember { mutableIntStateOf(0) }

    // Cada vez que la aplicación vuelve al frente, y con cada tratamiento nuevo, pregunta a core si
    // la farmacia corrigió o revocó alguno (HU-33). No basta con preguntar al abrirla desde cero:
    // Android la deja viva en segundo plano y el paciente casi nunca la cierra del todo. Sin
    // conexión no pasa nada: queda lo último que se supo.
    var vueltasAlFrente by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        vueltasAlFrente++
        onPauseOrDispose {}
    }
    LaunchedEffect(lista, vueltasAlFrente) {
        val ids = lista.map { it.carga.id }
        val consultados = withContext(Dispatchers.IO) { ClienteDeEstado(BuildConfig.URL_CORE).consultar(ids) } ?: return@LaunchedEffect
        withContext(Dispatchers.IO) { estadosGuardados.actualizar(consultados) }
        estados = estadosGuardados.leer()
    }


    fun leerCodigo(texto: String) {
        pantalla = when (val lectura = lector.leer(texto.trim())) {
            is Lectura.Aceptado -> Pantalla.Confirmar(lectura)
            is Lectura.Rechazado -> Pantalla.Rechazo(MensajeDeRechazo.de(lectura.motivo))
        }
    }

    /** Propone el calendario y lo muestra para que el paciente lo revise antes de activarlo (HU-14). */
    fun revisarPlan(t: TratamientoGuardado, conRutina: RutinaGuardada) {
        val ahora = LocalDateTime.now()
        // Un tramo siguiente con la misma posología sigue la cadencia del anterior (HU-21).
        val plan = AlmacenDelPlan(contexto).leer()
        val continuaDesde = Continuidad.detectar(t.carga, delPerfil(t.perfil)).mapNotNull { c ->
            val linea = Correcciones.linea(c.productoAnterior.etiqueta, c.productoAnterior.dosis)
            val esDe = Correcciones.esDe(c.anterior)
            val ultima = plan.filter { s -> s.perfil == t.perfil && s.lineas.any { it == linea && esDe(it, s.momento) } }.maxOfOrNull { it.momento }
            Continuidad.inicioDeTomas(c, ultima, ahora)?.let { c.producto.gtin to it }
        }.toMap()
        pantalla = Pantalla.Revisar(t, RevisionDelPlan(Planificacion.proponer(t, conRutina.rutina, ahora, continuaDesde)))
    }

    /**
     * Guarda el tratamiento con el plan ya revisado y programa las alarmas del tramo cubierto
     * (HU-08). Se guarda recién aquí: si la aplicación se cierra durante la revisión no queda un
     * tratamiento sin alarmas, y basta con volver a escanear el código. Si no quedó ninguna
     * alarma, faltan permisos: se dice, porque el sistema nunca debe aparentar estar activo sin
     * estarlo (CU-P-03).
     */
    fun programarAlarmas(t: TratamientoGuardado, revision: RevisionDelPlan) {
        val reemplazado = lista.firstOrNull { it.carga.id == t.carga.reemplazaA }
        if (tratamientos.guardar(t) == AlmacenDeTratamientos.Resultado.YaCargado) {
            pantalla = Pantalla.YaCargado
            return
        }
        // Un código de reemplazo (HU-33) sustituye al tratamiento que corrige: se quitan sus
        // alarmas antes de programar las nuevas, que pueden tener el mismo texto.
        if (reemplazado != null) {
            programador.quitarTomas(Correcciones.esDe(reemplazado), perfil = reemplazado.perfil)
            tratamientos.quitar(reemplazado.carga.id)
            estadosGuardados.quitar(reemplazado.carga.id)
            estados = estadosGuardados.leer()
        }
        lista = tratamientos.leer()
        val ahora = LocalDateTime.now()
        // Con otra posología, la nueva rige desde ahora: se quitan las tomas pendientes del tramo
        // anterior de ese producto (HU-21). El historial de respuestas no se toca.
        Continuidad.detectar(t.carga, delPerfil(t.perfil).filterNot { it.carga.id == t.carga.id }).filterNot { it.mismaPosologia }.forEach { c ->
            val linea = Correcciones.linea(c.productoAnterior.etiqueta, c.productoAnterior.dosis)
            val esDe = Correcciones.esDe(c.anterior)
            programador.quitarTomas({ texto, momento -> texto == linea && esDe(texto, momento) }, ahora, t.perfil)
        }
        val tomas = Planificacion.tomasDe(t, revision.planes)
        val programadas = programador.programar(PlanDeAlarmas.construir(tomas, ahora, t.perfil, Perfiles.orden(perfiles, t.perfil)), ahora)
        AvisosDeRetiroEnElTelefono.programar(contexto, ahora)
        // Desde el primer tratamiento, la farmacia puede avisarle una corrección (HU-33).
        RevisionDeCorrecciones.programar(contexto)
        // También si quedaron programadas pero el ahorro de batería puede retrasarlas (HU-24).
        pantalla = if (programadas == 0 || !Diagnostico.del(contexto).todoEnOrden) Pantalla.Permisos else Pantalla.Inicio
    }

    fun guardarRutina(guardada: RutinaGuardada, perfil: String = "") {
        if (perfil.isEmpty()) {
            rutinas.guardar(guardada)
            rutina = guardada
        } else {
            AlmacenDeRutina(contexto, perfil).guardar(guardada)
        }
        // La hora de acostarse cambia la del aviso de alarmas nocturnas.
        programador.reprogramarGuardadas()
        val pendiente = porProgramar
        porProgramar = null
        if (pendiente != null) {
            revisarPlan(pendiente, guardada)
        } else {
            pantalla = if (perfil.isEmpty()) Pantalla.Inicio else Pantalla.Perfiles
        }
    }

    // En el aviso de la primera vez, «Atrás» cierra la aplicación: no se entra sin leerlo.
    BackHandler(enabled = pantalla != Pantalla.Inicio && pantalla != Pantalla.Aviso(primeraVez = true)) {
        // Salir de la revisión no deja el tratamiento sin alarmas: se activan las propuestas.
        when (val p = pantalla) {
            is Pantalla.Revisar -> programarAlarmas(p.tratamiento, p.revision)
            else -> pantalla = Pantalla.Inicio
        }
    }

    // El modo simple cambia la letra de toda la aplicación (HU-23).
    TemaMiDosis(simple) { Surface(Modifier.fillMaxSize()) { Column(Modifier.fillMaxSize()) {
        // El encabezado con el logo va en todas las pantallas y ocupa el borde superior: las
        // pantallas ya no reservan ese espacio.
        EncabezadoMiDosis()
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {
        when (val p = pantalla) {
            Pantalla.Inicio -> Inicio(
                tratamientos = lista,
                perfiles = perfiles,
                alAbrirPerfiles = { pantalla = Pantalla.Perfiles },
                estados = estados,
                alDesactivarAlarmas = { t ->
                    // Lo confirma el paciente: la respuesta de core no va firmada (ver EstadoDeCodigo).
                    programador.quitarTomas(Correcciones.esDe(t), perfil = t.perfil)
                    estadosGuardados.marcarAlarmasDesactivadas(t.carga.id)
                    estados = estadosGuardados.leer()
                    versionDelPlan++
                },
                versionDelPlan = versionDelPlan,
                rutina = rutina,
                alCargar = { pantalla = Pantalla.Escanear },
                alAjustarRutina = { pantalla = Pantalla.Entrevistar(rutina?.let { Entrevista.desde(it.rutina) } ?: Entrevista()) },
                alAbrirPruebas = { pantalla = Pantalla.Pruebas },
                alRevisarPermisos = { pantalla = Pantalla.Permisos },
                alAbrirPrivacidad = { pantalla = Pantalla.Privacidad },
                alAbrirVoz = { pantalla = Pantalla.Voz },
                alAbrirAviso = { pantalla = Pantalla.Aviso(primeraVez = false) },
                alUsarModoSimple = { usarModoSimple(true) },
                alAbrirOpciones = { pantalla = Pantalla.Opciones },
                alVerCalendario = { pantalla = Pantalla.Calendario },
            )
            Pantalla.Calendario -> CalendarioDeTomas(alVolver = { pantalla = Pantalla.Inicio })
            Pantalla.Opciones -> Opciones(
                perfiles = perfiles,
                rutina = rutina,
                alAjustarRutina = { pantalla = Pantalla.Entrevistar(rutina?.let { Entrevista.desde(it.rutina) } ?: Entrevista()) },
                alAbrirVoz = { pantalla = Pantalla.Voz },
                alAbrirPerfiles = { pantalla = Pantalla.Perfiles },
                alAbrirPrivacidad = { pantalla = Pantalla.Privacidad },
                alAbrirAviso = { pantalla = Pantalla.Aviso(primeraVez = false) },
                alAbrirPruebas = { pantalla = Pantalla.Pruebas },
                alUsarModoCompleto = { usarModoSimple(false) },
                alVolver = { pantalla = Pantalla.Inicio },
            )
            is Pantalla.Aviso -> PantallaDeAviso(
                alEntender = if (p.primeraVez) ({ avisos.registrarLectura(); pantalla = Pantalla.Inicio }) else null,
                alVolver = if (p.primeraVez) null else ({ pantalla = Pantalla.Inicio }),
            )
            Pantalla.Privacidad -> Privacidad(
                alBorrar = {
                    Supresion.ejecutar(contexto)
                    lista = emptyList()
                    rutina = null
                    perfiles = almacenDePerfiles.leer()
                    porProgramar = null
                    // El archivo del modo simple también se borró: se vuelve al modo completo.
                    simple = modoSimple.activo()
                    pantalla = Pantalla.Borrado
                },
                alVolver = { pantalla = Pantalla.Inicio },
            )
            Pantalla.Voz -> LecturaEnVozAlta(alVolver = { pantalla = Pantalla.Inicio })
            Pantalla.Borrado -> Aviso(
                titulo = "Se borraron todos tus datos",
                explicacion = "Ya no queda en este teléfono ningún tratamiento, horario ni alarma de MiDosis.",
                alReintentar = null,
                alVolver = { pantalla = Pantalla.Inicio },
            )
            Pantalla.Escanear -> Marco("Carga tu tratamiento") {
                Text("Apunta la cámara al código impreso en el comprobante de la farmacia.")
                EscanerDeCodigo(alLeer = ::leerCodigo)
                if (BuildConfig.DEBUG) CodigoDePrueba(alGenerar = ::leerCodigo)
                TextButton(onClick = { pantalla = Pantalla.CodigoCorto }) { Text("¿No se puede leer? Escribe el código y el PIN") }
                OutlinedButton(onClick = { pantalla = Pantalla.Inicio }, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
            }
            Pantalla.CodigoCorto -> Marco("Escribe el código") {
                IngresoDeCodigoCorto(alObtener = ::leerCodigo, alCancelar = { pantalla = Pantalla.Escanear })
            }
            is Pantalla.Confirmar -> Confirmacion(
                carga = p.lectura.carga,
                reemplaza = lista.firstOrNull { it.carga.id == p.lectura.carga.reemplazaA },
                perfiles = perfiles,
                tratamientos = lista,
                alGuardar = { perfil ->
                    val nuevo = TratamientoGuardado(p.lectura.carga, Instant.now().epochSecond, p.lectura.kid, perfil)
                    val conRutina = rutinaDe(perfil)
                    when {
                        tratamientos.contiene(nuevo.carga.id) -> pantalla = Pantalla.YaCargado
                        conRutina == null -> {
                            // Con el primer tratamiento se pregunta la rutina (CU-P-02); el plan se
                            // revisa y se guarda al terminar la entrevista.
                            porProgramar = nuevo
                            pantalla = Pantalla.Entrevistar(Entrevista(), perfil)
                        }
                        else -> revisarPlan(nuevo, conRutina)
                    }
                },
                alCancelar = { pantalla = Pantalla.Inicio },
            )
            is Pantalla.Rechazo -> Aviso(
                titulo = stringResource(p.mensaje.titulo),
                explicacion = stringResource(p.mensaje.explicacion),
                alReintentar = { pantalla = Pantalla.Escanear },
                alVolver = { pantalla = Pantalla.Inicio },
            )
            Pantalla.YaCargado -> Aviso(
                titulo = "Este tratamiento ya está en tu teléfono",
                explicacion = "No se cargó de nuevo. Lo encuentras en la pantalla principal.",
                alReintentar = null,
                alVolver = { pantalla = Pantalla.Inicio },
            )
            is Pantalla.Entrevistar -> EntrevistaDeRutina(
                inicial = p.entrevista,
                alTerminar = { guardarRutina(RutinaGuardada(it, porDefecto = false), p.perfil) },
                alOmitir = { guardarRutina(RutinaGuardada(Rutina.POR_DEFECTO, porDefecto = true), p.perfil) },
            )
            Pantalla.Perfiles -> PantallaDePerfiles(
                perfiles = perfiles,
                tratamientos = lista,
                alGuardar = { nuevos ->
                    almacenDePerfiles.guardar(nuevos)
                    perfiles = almacenDePerfiles.leer()
                },
                alAjustarHorarios = { perfil ->
                    pantalla = Pantalla.Entrevistar(rutinaDe(perfil)?.let { Entrevista.desde(it.rutina) } ?: Entrevista(), perfil)
                },
                alVolver = { pantalla = Pantalla.Inicio },
            )
            is Pantalla.Revisar -> RevisarPlan(
                inicial = p.revision,
                rutina = rutinaDe(p.tratamiento.perfil)?.rutina ?: Rutina.POR_DEFECTO,
                alConfirmar = { programarAlarmas(p.tratamiento, it) },
                alUsarPropuesto = { programarAlarmas(p.tratamiento, p.revision) },
            )
            Pantalla.Permisos -> PermisosDeAlarmas(
                alListo = { programador.reprogramarGuardadas(); pantalla = Pantalla.Inicio },
            )
            Pantalla.Pruebas -> Column {
                TextButton(onClick = { pantalla = Pantalla.Inicio }, modifier = Modifier.safeDrawingPadding()) { Text("← Volver") }
                PruebaDeAlarmas(rutina) { pantalla = Pantalla.Entrevistar(rutina?.let { Entrevista.desde(it.rutina) } ?: Entrevista()) }
            }
        }
        }
    } } }
}

@Composable
private fun Inicio(
    tratamientos: List<TratamientoGuardado>,
    perfiles: List<Perfil>,
    alAbrirPerfiles: () -> Unit,
    estados: Map<String, EstadoDeCodigo>,
    alDesactivarAlarmas: (TratamientoGuardado) -> Unit,
    versionDelPlan: Int,
    rutina: RutinaGuardada?,
    alCargar: () -> Unit,
    alAjustarRutina: () -> Unit,
    alAbrirPruebas: () -> Unit,
    alRevisarPermisos: () -> Unit,
    alAbrirPrivacidad: () -> Unit,
    alAbrirVoz: () -> Unit,
    alAbrirAviso: () -> Unit,
    alUsarModoSimple: () -> Unit,
    alAbrirOpciones: () -> Unit,
    alVerCalendario: () -> Unit,
) {
    val simple = LocalModoSimple.current
    Marco(null) {
        if (tratamientos.isEmpty()) {
            Bienvenida()
        } else {
            TituloDePantalla("Tus medicamentos")
            val hoy = LocalDate.now()
            // De cada medicamento, solo el último tramo cargado; los anteriores quedan guardados
            // con su historial (HU-21).
            // Con varios perfiles, los medicamentos van bajo el apodo y el color de cada uno (HU-31).
            val vigentes = Continuidad.vigentes(tratamientos).groupBy({ it.first }, { it.second })
            val porPerfil = vigentes.entries.groupBy { (t, _) -> t.perfil }
            fun delMismo(t: TratamientoGuardado) = tratamientos.filter { it.perfil == t.perfil }
            porPerfil.forEach { (perfilId, deEste) ->
                if (perfiles.size > 1) perfiles.firstOrNull { it.id == perfilId }?.let { MarcaDePerfil(it) }
                deEste.forEach { (t, productos) ->
                    productos.forEach { p ->
                        TarjetaDeMedicamento(
                            Resumen.de(p, t.carga.emitidoEn, hoy, inicio = Continuidad.inicioDeCobertura(t, p, delMismo(t))),
                            tramo = Continuidad.numeroDeTramo(t, p, delMismo(t)),
                        )
                    }
                    EstadoDelTratamiento(t, estados[t.carga.id], alDesactivar = { alDesactivarAlarmas(t) })
                }
            }
            ProximaToma(versionDelPlan, alRevisar = alRevisarPermisos, alVerCalendario = alVerCalendario)
            Text(LEYENDA, style = MaterialTheme.typography.bodySmall)
        }
        Button(onClick = alCargar, modifier = Modifier.fillMaxWidth().heightIn(min = if (simple) 72.dp else 56.dp)) {
            Text(if (tratamientos.isEmpty()) "Cargar mi tratamiento" else "Cargar otro tratamiento")
        }
        // En el modo simple, la pantalla principal es ver y cargar el tratamiento; lo demás
        // queda a un toque, en «Más opciones» (HU-23).
        if (simple) {
            OutlinedButton(onClick = alAbrirOpciones, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                Text("Más opciones")
            }
        } else {
            if (rutina?.porDefecto == true) {
                Text("Usamos horarios habituales. Ajústalos para que las alarmas calcen con tu día.")
            }
            GrupoDeOpciones(
                "Para ti",
                listOfNotNull(
                    "Modo simple: letra más grande y una cosa a la vez" to alUsarModoSimple,
                    rutina?.let { "Ajustar mis horarios" to alAjustarRutina },
                    "Lectura en voz alta" to alAbrirVoz,
                    (if (perfiles.size > 1) "Personas en este teléfono (${perfiles.size})" else "¿Cuidas a otra persona? Agrega su perfil") to alAbrirPerfiles,
                ),
            )
            GrupoDeOpciones(
                "Ayuda y privacidad",
                listOfNotNull(
                    "Privacidad y mis datos" to alAbrirPrivacidad,
                    "Uso, cuándo consultar y responsabilidad" to alAbrirAviso,
                    ("Herramientas de prueba" to alAbrirPruebas).takeIf { BuildConfig.DEBUG },
                ),
            )
        }
    }
}

/**
 * Lo que en el modo completo está en la pantalla principal, en botones grandes, uno bajo otro
 * (HU-23). Aquí también se vuelve al modo completo.
 */
@Composable
private fun Opciones(
    perfiles: List<Perfil>,
    rutina: RutinaGuardada?,
    alAjustarRutina: () -> Unit,
    alAbrirVoz: () -> Unit,
    alAbrirPerfiles: () -> Unit,
    alAbrirPrivacidad: () -> Unit,
    alAbrirAviso: () -> Unit,
    alAbrirPruebas: () -> Unit,
    alUsarModoCompleto: () -> Unit,
    alVolver: () -> Unit,
) {
    @Composable
    fun Opcion(texto: String, alTocar: () -> Unit) {
        OutlinedButton(onClick = alTocar, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
            Text(texto, textAlign = TextAlign.Center)
        }
    }
    Marco("Más opciones") {
        if (rutina != null) Opcion("Ajustar mis horarios", alAjustarRutina)
        Opcion("Lectura en voz alta", alAbrirVoz)
        Opcion(if (perfiles.size > 1) "Personas en este teléfono" else "Agregar a otra persona", alAbrirPerfiles)
        Opcion("Privacidad y mis datos", alAbrirPrivacidad)
        Opcion("Uso, cuándo consultar y responsabilidad", alAbrirAviso)
        if (BuildConfig.DEBUG) Opcion("Herramientas de prueba", alAbrirPruebas)
        Button(onClick = alVolver, modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)) { Text("Volver al inicio") }
        // Lo que menos se usa, al final.
        Text("El modo completo muestra todas las opciones en la pantalla principal, con letra normal.")
        Opcion("Usar el modo completo", alUsarModoCompleto)
    }
}

/**
 * Las dos cifras de la HU-19 a la vista, sin navegar: cuánto dura el tratamiento indicado y
 * hasta cuándo alcanza lo retirado. Nunca dice «terminado» mientras falte retirar (RN-07).
 */
@Composable
private fun TarjetaDeMedicamento(r: Resumen, tramo: Int = 1) {
    val alerta = r.estado == Resumen.Estado.VOLVER_PRONTO || r.estado == Resumen.Estado.SE_ACABO
    // La franja se pone roja cuando hay que volver a la farmacia; el texto lo dice igual,
    // el color nunca va solo.
    TarjetaConFranja(franja = if (alerta) MaterialTheme.colorScheme.error else VERDE_DE_MARCA) {
            NombreDeMedicamento(r.etiqueta)
            if (tramo > 1) {
                Text(
                    "Retiro número $tramo de este tratamiento",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val indicado = dias(r.indicadoDias.toLong())
            val alcanza = "${r.alcanzaHasta.format(FECHA)} (${dias(r.cubiertoDias.toLong())})"
            // Con la letra grande del modo simple, los dos datos uno bajo otro.
            if (LocalModoSimple.current) {
                Dato("Tratamiento indicado", indicado)
                Dato("Lo que retiraste alcanza hasta el", alcanza)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.weight(1f)) { Dato("Tratamiento indicado", indicado) }
                    Box(Modifier.weight(1f)) { Dato("Lo que retiraste alcanza hasta el", alcanza) }
                }
            }
            val estado = when (r.estado) {
                Resumen.Estado.COMPLETO -> "Con lo que retiraste completas el tratamiento indicado."
                Resumen.Estado.AL_DIA -> "Te quedan ${dias(r.quedanDias)} de medicamento."
                Resumen.Estado.VOLVER_PRONTO ->
                    "Te quedan ${dias(r.quedanDias)}: vuelve a la farmacia a retirar lo que sigue."
                Resumen.Estado.SE_ACABO ->
                    "Se te acabó el ${r.alcanzaHasta.format(FECHA)}. Tu tratamiento sigue: retira lo que falta en la farmacia."
            }
            Etiqueta(
                estado,
                fondo = if (alerta) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                color = if (alerta) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
            )
    }
}

/** Sin tratamientos todavía: el logo grande y qué hace la aplicación, sobre verde claro. */
@Composable
private fun Bienvenida() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(R.drawable.isotipo), contentDescription = null, modifier = Modifier.size(64.dp))
            Text(
                "Te recordamos tus medicamentos a la hora que corresponde",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.semantics { heading() },
            )
            Text("Aunque no tengas internet.", color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(
                "No necesitas crear una cuenta ni dar tu nombre: todo queda en tu teléfono.",
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

/**
 * La referencia del tratamiento, que el paciente le dicta a la farmacia para corregirlo, y lo
 * que la farmacia haya dicho de él (HU-33).
 */
@Composable
private fun EstadoDelTratamiento(t: TratamientoGuardado, estado: EstadoDeCodigo?, alDesactivar: () -> Unit) {
    val aviso = when (estado) {
        is EstadoDeCodigo.Corregido -> "La farmacia corrigió este tratamiento." to when {
            estado.suspender && estado.alarmasDesactivadas ->
                "Deja de tomarlo desde ya: sus alarmas están desactivadas. Pide en tu farmacia el código nuevo y cárgalo."
            estado.suspender -> "Deja de tomarlo desde ya. Pide en tu farmacia el código nuevo y cárgalo."
            else ->
                "Sigue tomándolo como hasta ahora hasta que cargues el código nuevo. Pídelo en tu farmacia."
        }
        EstadoDeCodigo.Revocado -> "La farmacia anuló este código." to
            "Consulta en tu farmacia antes de seguir con este tratamiento."
        else -> null
    }
    if (aviso != null) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(aviso.first, style = MaterialTheme.typography.titleMedium)
                Text(aviso.second)
                if (estado is EstadoDeCodigo.Corregido && estado.suspender && !estado.alarmasDesactivadas) {
                    Button(onClick = alDesactivar, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Desactivar sus alarmas")
                    }
                }
            }
        }
    }
    Text(
        "Referencia: ${Correcciones.referencia(t.carga.id)}",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.semantics { contentDescription = "Referencia del tratamiento: ${Correcciones.referencia(t.carga.id).toList().joinToString(" ")}" },
    )
}

private val FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy")

private fun dias(n: Long): String = if (n == 1L) "1 día" else "$n días"

/**
 * El código continúa un tratamiento que ya está en el teléfono (HU-21). Con la misma posología
 * las tomas siguen donde quedaron; con otra, se muestran ambas y la nueva rige desde hoy.
 */
@Composable
private fun AvisoDeContinuacion(c: Continuacion) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Continúa tu tratamiento de ${c.producto.etiqueta}", style = MaterialTheme.typography.titleMedium)
            if (c.mismaPosologia) {
                Text("Las tomas siguen donde quedaron, sin repetir ni saltar ninguna. Tu historial se conserva.")
            } else {
                Text("La farmacia cambió cómo tomarlo. Desde hoy rige lo nuevo:")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Antes", style = MaterialTheme.typography.labelLarge)
                        Text("${c.productoAnterior.dosis}, ${describirIntervalo(c.productoAnterior.intervalo)}")
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Desde hoy", style = MaterialTheme.typography.labelLarge)
                        Text("${c.producto.dosis}, ${describirIntervalo(c.producto.intervalo)}", style = MaterialTheme.typography.titleSmall)
                    }
                }
                Text("Las tomas pendientes del retiro anterior se quitan. Tu historial se conserva.")
            }
        }
    }
}

/** Lo que trae el código, para que el paciente lo revise antes de guardarlo. */
@Composable
private fun Confirmacion(
    carga: Carga,
    reemplaza: TratamientoGuardado?,
    perfiles: List<Perfil>,
    tratamientos: List<TratamientoGuardado>,
    alGuardar: (String) -> Unit,
    alCancelar: () -> Unit,
) {
    // Con un solo perfil no hay nada que elegir. Con dos o más, ninguno viene preseleccionado
    // (RN-22). Un código de reemplazo va al perfil del tratamiento que corrige.
    var elegido by remember {
        mutableStateOf(reemplaza?.perfil ?: perfiles.singleOrNull()?.id)
    }
    val delPerfil = perfiles.firstOrNull { it.id == elegido }.takeIf { perfiles.size > 1 }
    val simple = LocalModoSimple.current
    val porElegir = perfiles.size > 1 && reemplaza == null
    // En el modo simple, elegir la persona es una pantalla aparte, antes de revisar (HU-23).
    if (simple && porElegir && elegido == null) {
        Marco("¿Para quién es este tratamiento?") {
            perfiles.forEach { p ->
                OutlinedButton(onClick = { elegido = p.id }, modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)) {
                    MarcaDePerfil(p)
                }
            }
            OutlinedButton(onClick = alCancelar, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) { Text("No guardar") }
        }
        return
    }
    Marco("Revisa tu tratamiento") {
        Text("Entregado por la farmacia ${carga.emisor}.")
        if (porElegir && simple) {
            delPerfil?.let { MarcaDePerfil(it) }
            TextButton(onClick = { elegido = null }) { Text("Es para otra persona") }
        }
        if (porElegir && !simple) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("¿Para quién es este tratamiento?", style = MaterialTheme.typography.titleMedium)
                    perfiles.forEach { p ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                .selectable(selected = elegido == p.id, role = Role.RadioButton) { elegido = p.id },
                        ) {
                            RadioButton(selected = elegido == p.id, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            MarcaDePerfil(p)
                        }
                    }
                }
            }
        }
        if (porElegir) {
            elegido?.let { e ->
                Perfiles.principiosEnOtroPerfil(carga, e, tratamientos, perfiles).forEach { (principio, otro) ->
                    Text(
                        "Atención: ${otro.apodo} ya tiene $principio. Revisa que estés cargando en el perfil correcto.",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        elegido?.let { e -> Continuidad.detectar(carga, tratamientos.filter { it.perfil == e }).forEach { c -> AvisoDeContinuacion(c) } }
        if (reemplaza != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Este código corrige un tratamiento tuyo", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Reemplaza a ${reemplaza.carga.productos.joinToString(", ") { it.etiqueta }} " +
                            "(referencia ${Correcciones.referencia(reemplaza.carga.id)}). Al guardarlo se quitan sus " +
                            "alarmas y quedan las de este.",
                    )
                }
            }
        }
        carga.productos.forEach { p ->
            TarjetaConFranja {
                // El apodo y el color junto a cada medicamento (HU-31).
                delPerfil?.let { MarcaDePerfil(it) }
                NombreDeMedicamento(p.etiqueta)
                Text("${p.dosis}, ${describirIntervalo(p.intervalo)}", style = MaterialTheme.typography.titleMedium)
                // «Con alimentos», «En ayunas»: con esto la aplicación ubica las tomas en tu rutina.
                if (p.observaciones.isNotEmpty()) {
                    Text(
                        p.observaciones.joinToString(" · ") { TextoDeLocucion.frase(it).replaceFirstChar(Char::uppercase) },
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                p.nota?.let { Text(it) }
            }
        }
        Text(LEYENDA, style = MaterialTheme.typography.bodySmall)
        Button(
            onClick = { elegido?.let(alGuardar) },
            enabled = elegido != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = if (simple) 72.dp else 56.dp),
        ) { Text(delPerfil?.let { "Guardar para ${it.apodo}" } ?: "Guardar en mi teléfono") }
        if (elegido == null) Text("Elige para quién es antes de guardar.", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = alCancelar, modifier = Modifier.fillMaxWidth()) { Text("No guardar") }
    }
}

@Composable
private fun Aviso(titulo: String, explicacion: String, alReintentar: (() -> Unit)?, alVolver: () -> Unit) {
    Marco(titulo) {
        Text(explicacion)
        alReintentar?.let { Button(onClick = it, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Escanear otro código") } }
        OutlinedButton(onClick = alVolver, modifier = Modifier.fillMaxWidth()) { Text("Volver al inicio") }
    }
}

/** En depuración, mientras no exista la emisión real (HU-01): un código válido generado aquí. */
@Composable
private fun CodigoDePrueba(alGenerar: (String) -> Unit) {
    val contexto = LocalContext.current
    val ejemplos = remember {
        runCatching {
            val firmantes = contexto.assets.open("firmantes-de-prueba.json").bufferedReader().use { it.readText() }
            val contenido = ClavesEmpaquetadas.cargar(contexto).contenido("prueba-c1") ?: error("sin clave de contenido")
            CodigosDeEjemplo.desdeJson(firmantes, contenido)
        }.getOrNull()
    } ?: return
    TextButton(onClick = { alGenerar(ejemplos.generar(CodigosDeEjemplo.Caso.VALIDO, Instant.now().epochSecond)) }) {
        Text("Usar un código de prueba")
    }
}

@Composable
private fun Marco(titulo: String?, contenido: @Composable () -> Unit) {
    Column(
        modifier = Modifier.safeDrawingPadding().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // En la pantalla principal el encabezado ya dice «MiDosis»: no se repite.
        titulo?.let { TituloDePantalla(it) }
        contenido()
    }
}

/** RN-16: toda pantalla de tratamiento la muestra. */
internal const val LEYENDA = "Ante cualquier duda, consulte a su médico o químico farmacéutico."

/** PT12H se lee «cada 12 horas»; PT24H, «una vez al día». */
internal fun describirIntervalo(iso: String): String {
    val minutos = cl.midosis.credencial.CodecDeCarga.minutos(iso)
    return when {
        minutos == 24 * 60 -> "una vez al día"
        minutos % (24 * 60) == 0 -> "cada ${minutos / (24 * 60)} días"
        minutos % 60 == 0 -> if (minutos == 60) "cada 1 hora" else "cada ${minutos / 60} horas"
        else -> "cada ${minutos / 60} h ${minutos % 60} min"
    }
}
