package pe.farmaguard.yberia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.delay
import pe.farmaguard.yberia.modelo.EstadoTomaYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.MomentoComidaYberia
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import pe.farmaguard.yberia.modelo.TomaRegistradaYberia
import pe.farmaguard.yberia.servicio.MedicamentoYberiaService
import pe.farmaguard.yberia.servicio.RecordatorioYberiaService
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val HORA_ISO_YBERIA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val HORA_YBERIA: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val FECHA_YBERIA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val DIA_SEMANA_YBERIA: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.forLanguageTag("es-PE"))
private const val MAX_SEMANAS_YBERIA = 52
private const val REVISION_MS_YBERIA = 20_000L

private enum class VistaRecordatoriosYberia(val tituloYberia: String) {
    AGENDA("Agenda"),
    HISTORIAL("Historial")
}

private enum class FrecuenciaYberia(val etiquetaYberia: String, val horasYberia: Int) {
    UNA_VEZ("1 vez al día", 24),
    DOS_VECES("2 veces al día", 12),
    CADA_8("Cada 8 horas", 8),
    CON_COMIDAS("Con cada comida", 8),
    CADA_6("Cada 6 horas", 6),
    CADA_4("Cada 4 horas", 4),
    SEMANAL("1 vez por semana", 24);

    companion object {
        fun de(r: RecordatorioYberia): FrecuenciaYberia = when {
            r.semanal -> SEMANAL
            r.conComidas -> CON_COMIDAS
            else -> entries.filter { it != CON_COMIDAS && it != SEMANAL }.firstOrNull { it.horasYberia <= r.frecuenciaHoras } ?: UNA_VEZ
        }

        fun para(horas: Int): FrecuenciaYberia =
            entries.filter { it != CON_COMIDAS && it != SEMANAL }.firstOrNull { it.horasYberia <= horas } ?: UNA_VEZ
    }
}

private class FormularioYberia {
    var medicamentoYberia by mutableStateOf("")
    var momentoYberia by mutableStateOf(MomentoComidaYberia.DESPUES)
    var frecuenciaYberia by mutableStateOf(FrecuenciaYberia.CADA_8)
    var horaYberia by mutableStateOf(LocalTime.now().plusHours(1).truncatedTo(ChronoUnit.HOURS))
    var duracionYberia by mutableIntStateOf(5)
    var notasYberia by mutableStateOf("")
    var mensajeYberia by mutableStateOf("")
    var enEdicionYberia by mutableStateOf<RecordatorioYberia?>(null)
    var mostrarSugerenciasYberia by mutableStateOf(true)

    val semanal: Boolean get() = frecuenciaYberia == FrecuenciaYberia.SEMANAL
    val maximoDuracion: Int get() = if (semanal) MAX_SEMANAS_YBERIA else 365

    fun cambiarFrecuencia(valor: FrecuenciaYberia) {
        val antes = semanal
        frecuenciaYberia = valor
        if (antes != semanal) duracionYberia = if (semanal) 4 else 5
    }

    fun reiniciar() {
        enEdicionYberia = null
        medicamentoYberia = ""
        notasYberia = ""
        mensajeYberia = ""
        momentoYberia = MomentoComidaYberia.DESPUES
        frecuenciaYberia = FrecuenciaYberia.CADA_8
        duracionYberia = 5
        horaYberia = LocalTime.now().plusHours(1).truncatedTo(ChronoUnit.HOURS)
        mostrarSugerenciasYberia = true
    }
}

private fun textoMomento(momento: MomentoComidaYberia): String = when (momento) {
    MomentoComidaYberia.ANTES -> "Antes"
    MomentoComidaYberia.DURANTE -> "Durante"
    MomentoComidaYberia.DESPUES -> "Después"
    MomentoComidaYberia.INDIFERENTE -> "Da igual"
}

@Composable
fun RecordatoriosPantallaYberia(
    recordatorioYberiaService: RecordatorioYberiaService,
    medicamentoYberiaService: MedicamentoYberiaService,
    amplio: Boolean
) {
    val contexto = LocalContext.current
    val catalogo = remember { medicamentoYberiaService.listarTodos() }
    val formulario = remember { FormularioYberia() }
    var version by remember { mutableIntStateOf(0) }
    var ahora by remember { mutableStateOf(LocalDateTime.now()) }
    var porEliminar by remember { mutableStateOf<RecordatorioYberia?>(null) }
    var formularioAbierto by remember { mutableStateOf(false) }
    var vista by remember { mutableStateOf(VistaRecordatoriosYberia.AGENDA) }
    val desplazamiento = rememberScrollState()

    DisposableEffect(recordatorioYberiaService) {
        val oyente: () -> Unit = { version++ }
        recordatorioYberiaService.alCambiar(oyente)
        onDispose { recordatorioYberiaService.quitarOyente(oyente) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(REVISION_MS_YBERIA)
            ahora = LocalDateTime.now()
        }
    }

    val recordatorios = remember(version, ahora) { recordatorioYberiaService.listar() }
    val historial = remember(version, ahora, vista) {
        if (vista == VistaRecordatoriosYberia.HISTORIAL) recordatorioYberiaService.historial(ahora) else emptyList()
    }
    val notificacionesActivas = remember(version, ahora) { NotificationManagerCompat.from(contexto).areNotificationsEnabled() }

    fun abrirNuevo() {
        formulario.reiniciar()
        formularioAbierto = true
    }

    fun editar(r: RecordatorioYberia) {
        formulario.enEdicionYberia = r
        formulario.medicamentoYberia = r.medicamento
        formulario.mostrarSugerenciasYberia = false
        formulario.momentoYberia = r.momentoComida
        formulario.cambiarFrecuencia(FrecuenciaYberia.de(r))
        val cantidad = if (r.semanal) (r.duracionDias - 1) / 7 + 1 else r.duracionDias
        formulario.duracionYberia = cantidad.coerceAtMost(formulario.maximoDuracion)
        formulario.horaYberia = LocalTime.parse(r.horaInicio)
        formulario.notasYberia = r.notas ?: ""
        formulario.mensajeYberia = ""
        formularioAbierto = true
    }

    fun guardar() {
        val nombre = formulario.medicamentoYberia.trim()
        val edicion = formulario.enEdicionYberia
        var hora = formulario.horaYberia.truncatedTo(ChronoUnit.MINUTES)
        var fechaInicio = edicion?.fechaInicio ?: LocalDate.now().toString()
        var horasFijas: String? = null
        if (formulario.frecuenciaYberia == FrecuenciaYberia.CON_COMIDAS) {
            val horas = RecordatorioYberiaService.horasConCadaComida(formulario.momentoYberia)
            horasFijas = horas.joinToString(",") { it.format(HORA_ISO_YBERIA) }
            if (edicion == null) {
                val plan = RecordatorioYberiaService.planConComidas(formulario.momentoYberia, 8, LocalDateTime.now(), siempre = true)!!
                hora = plan.primera.toLocalTime()
                fechaInicio = plan.primera.toLocalDate().toString()
            } else {
                hora = horas.first()
            }
        }
        val recordatorioYberia = if (formulario.semanal) {
            RecordatorioYberia.cadaDias(
                nombre, 7, (formulario.duracionYberia - 1) * 7 + 1, formulario.momentoYberia,
                hora.format(HORA_ISO_YBERIA), fechaInicio, formulario.notasYberia.trim()
            )
        } else {
            RecordatorioYberia(
                medicamento = nombre,
                frecuenciaHoras = formulario.frecuenciaYberia.horasYberia,
                duracionDias = formulario.duracionYberia,
                momentoComida = formulario.momentoYberia,
                horaInicio = hora.format(HORA_ISO_YBERIA),
                fechaInicio = fechaInicio,
                notas = formulario.notasYberia.trim(),
                horasFijas = horasFijas
            )
        }
        try {
            if (edicion?.id != null) {
                recordatorioYberiaService.editar(edicion.id, recordatorioYberia)
            } else {
                recordatorioYberiaService.guardar(recordatorioYberia)
            }
        } catch (e: IllegalArgumentException) {
            formulario.mensajeYberia = e.message ?: ""
            return
        }
        formularioAbierto = false
        formulario.reiniciar()
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(desplazamiento)
                .padding(horizontal = if (amplio) 20.dp else 14.dp, vertical = 6.dp)
        ) {
            Column(Modifier.widthIn(max = 760.dp).align(Alignment.CenterHorizontally)) {
                SegmentadoYberia(
                    VistaRecordatoriosYberia.entries, vista, { it.tituloYberia }, { vista = it },
                    Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                if (!notificacionesActivas) {
                    AvisoPermisoNotificacionesYberia()
                    Spacer(Modifier.height(10.dp))
                }
                when (vista) {
                    VistaRecordatoriosYberia.AGENDA -> AgendaYberia(
                        recordatorios, recordatorioYberiaService, ahora, ::editar
                    ) { porEliminar = it }
                    VistaRecordatoriosYberia.HISTORIAL -> HistorialYberia(historial) { toma ->
                        recordatorioYberiaService.registrarToma(toma.recordatorioId, toma.programada, EstadoTomaYberia.TOMADA)
                    }
                }
                Spacer(Modifier.height(96.dp))
            }
        }
        ExtendedFloatingActionButton(
            onClick = ::abrirNuevo,
            containerColor = LocalPaletaYberia.current.acento,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            IconosYberia.Mas(16.dp, Color.White)
            Spacer(Modifier.width(10.dp))
            Text("Nuevo recordatorio", fontWeight = FontWeight.Bold)
        }
    }

    if (formularioAbierto) {
        Dialog(
            onDismissRequest = { formularioAbierto = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            BarrasDialogoYberia()
            Box(
                Modifier
                    .fillMaxSize()
                    .background(LocalPaletaYberia.current.fondo)
                    .safeDrawingPadding()
                    .imePadding()
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    Column(Modifier.widthIn(max = 640.dp).align(Alignment.CenterHorizontally)) {
                        FormularioRecordatorioYberia(
                            formulario, catalogo, recordatorioYberiaService,
                            alElegir = { m ->
                                formulario.medicamentoYberia = m.nombre
                                formulario.mostrarSugerenciasYberia = false
                                sugerirDesdeCatalogo(formulario, m)
                            },
                            alGuardar = ::guardar,
                            alCancelar = { formularioAbierto = false }
                        )
                    }
                }
            }
        }
    }

    porEliminar?.let { r ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar recordatorio") },
            text = { Text("¿Eliminar el recordatorio de " + r.medicamento + "?") },
            confirmButton = {
                TextButton(onClick = {
                    porEliminar = null
                    r.id?.let { recordatorioYberiaService.eliminar(it) }
                }) { Text("Sí") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("No") } }
        )
    }
}

private fun sugerirDesdeCatalogo(formulario: FormularioYberia, m: MedicamentoYberia) {
    formulario.momentoYberia = m.momentoComida
    if (RecordatorioYberiaService.esSemanal(m)) {
        formulario.cambiarFrecuencia(FrecuenciaYberia.SEMANAL)
        return
    }
    val horas = RecordatorioYberiaService.frecuenciaPara(m.unidadesDiaHabitual)
    val conComidas = horas == 8 && m.momentoComida != MomentoComidaYberia.INDIFERENTE
    formulario.cambiarFrecuencia(if (conComidas) FrecuenciaYberia.CON_COMIDAS else FrecuenciaYberia.para(horas))
    formulario.duracionYberia = RecordatorioYberiaService.diasSugeridos(m)
    if (m.momentoComida != MomentoComidaYberia.INDIFERENTE && horas >= 12) {
        formulario.horaYberia = RecordatorioYberiaService.horaDeComida(RecordatorioYberiaService.COMIDAS.first(), m.momentoComida)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormularioRecordatorioYberia(
    formulario: FormularioYberia,
    catalogo: List<MedicamentoYberia>,
    recordatorioYberiaService: RecordatorioYberiaService,
    alElegir: (MedicamentoYberia) -> Unit,
    alGuardar: () -> Unit,
    alCancelar: () -> Unit
) {
    val paleta = LocalPaletaYberia.current
    var elegirHora by remember { mutableStateOf(false) }
    val edicion = formulario.enEdicionYberia
    val inicio = edicion?.let { recordatorioYberiaService.fechaInicio(it) }
    val conComidas = formulario.frecuenciaYberia == FrecuenciaYberia.CON_COMIDAS

    Row(verticalAlignment = Alignment.CenterVertically) {
        BotonIconoYberia(alCancelar, "Cerrar") { IconosYberia.Cerrar(14.dp, paleta.textoSecundario) }
        Spacer(Modifier.width(6.dp))
        TextoYberia(if (edicion != null) "Editar recordatorio" else "Nuevo recordatorio", EstilosYberia.h2)
    }
    Spacer(Modifier.height(8.dp))
    TarjetaYberia(relleno = 18.dp) {
        TextoYberia(
            "Te avisaremos con un sonido propio de FarmaGuard a la hora de cada toma, aunque la app esté cerrada.",
            EstilosYberia.normal,
            paleta.textoSecundario
        )
        CampoFormularioYberia("¿Qué medicamento?") {
            CampoBusquedaYberia(
                texto = formulario.medicamentoYberia,
                alCambiar = {
                    formulario.medicamentoYberia = it
                    formulario.mostrarSugerenciasYberia = true
                },
                catalogo = catalogo,
                ayuda = "Busca en el catálogo o escribe el nombre",
                alElegir = alElegir,
                mostrarSugerencias = formulario.mostrarSugerenciasYberia
            )
        }
        CampoFormularioYberia("¿Cuándo, respecto a la comida?") {
            SegmentadoYberia(
                MomentoComidaYberia.entries, formulario.momentoYberia, ::textoMomento, { formulario.momentoYberia = it },
                Modifier.fillMaxWidth()
            )
        }
        CampoFormularioYberia("¿Con qué frecuencia?") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FrecuenciaYberia.entries.forEach { opcion ->
                    OpcionYberia(opcion.etiquetaYberia, opcion == formulario.frecuenciaYberia) { formulario.cambiarFrecuencia(opcion) }
                }
            }
        }
        if (formulario.semanal) {
            Spacer(Modifier.height(6.dp))
            val dia = (inicio ?: LocalDate.now()).format(DIA_SEMANA_YBERIA)
            TextoYberia(
                if (edicion != null) "Una sola toma cada $dia." else "Una sola toma cada $dia, empezando hoy.",
                EstilosYberia.pequeno,
                paleta.textoSecundario
            )
        }

        if (conComidas) {
            CampoFormularioYberia("Horarios") {
                val horas = RecordatorioYberiaService.horasConCadaComida(formulario.momentoYberia)
                TarjetaYberia(fondo = paleta.acentoSuave, conBorde = false, relleno = 12.dp) {
                    TextoYberia(
                        "Desayuno " + horas[0].format(HORA_YBERIA) + " · Almuerzo " + horas[1].format(HORA_YBERIA) +
                            " · Cena " + horas[2].format(HORA_YBERIA),
                        EstilosYberia.h4,
                        paleta.acento
                    )
                    TextoYberia(
                        "Se ajusta según si va antes, durante o después de comer.",
                        EstilosYberia.pequeno,
                        paleta.textoSecundario
                    )
                }
            }
        } else {
            CampoFormularioYberia(
                if (inicio == null || inicio == LocalDate.now()) "Primera toma (hoy)" else "Primera toma (" + inicio.format(FECHA_YBERIA) + ")"
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(EstilosYberia.ARCO))
                        .background(paleta.superficie)
                        .border(1.dp, paleta.lineaSuave, RoundedCornerShape(EstilosYberia.ARCO))
                        .clickable { elegirHora = true },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconosYberia.Reloj(20.dp)
                        TextoYberia(formulario.horaYberia.format(HORA_YBERIA), EstilosYberia.h2)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Desayuno", "Almuerzo", "Cena").zip(RecordatorioYberiaService.COMIDAS).forEach { (nombre, comida) ->
                        val hora = RecordatorioYberiaService.horaDeComida(comida, formulario.momentoYberia)
                        BotonSecundarioYberia(nombre, { formulario.horaYberia = hora }, Modifier.weight(1f), pequeno = true)
                    }
                }
            }
        }

        CampoFormularioYberia(if (formulario.semanal) "¿Por cuántas semanas?" else "¿Por cuántos días?") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .background(paleta.superficie, RoundedCornerShape(EstilosYberia.ARCO))
                    .border(1.dp, paleta.lineaSuave, RoundedCornerShape(EstilosYberia.ARCO))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BotonCirculoYberia("−", "Uno menos", formulario.duracionYberia > 1) {
                    formulario.duracionYberia = (formulario.duracionYberia - 1).coerceAtLeast(1)
                }
                TextoYberia(
                    formulario.duracionYberia.toString() + if (formulario.semanal) " semanas" else if (formulario.duracionYberia == 1) " día" else " días",
                    EstilosYberia.h3,
                    modifier = Modifier.weight(1f),
                    alineacion = TextAlign.Center
                )
                BotonCirculoYberia("+", "Uno más", formulario.duracionYberia < formulario.maximoDuracion) {
                    formulario.duracionYberia = (formulario.duracionYberia + 1).coerceAtMost(formulario.maximoDuracion)
                }
            }
        }

        CampoFormularioYberia("Notas (opcional)") {
            CampoTextoYberia(
                valor = formulario.notasYberia,
                alCambiar = { formulario.notasYberia = it },
                ayuda = "Ej.: con un vaso de agua, no manejar",
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(18.dp))
        BotonPrimarioYberia(
            if (edicion != null) "Guardar cambios" else "Guardar recordatorio",
            alGuardar,
            Modifier.fillMaxWidth(),
            conMas = edicion == null
        )
        if (formulario.mensajeYberia.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            TextoYberia(formulario.mensajeYberia, EstilosYberia.pequeno, paleta.textoNivel(NivelRiesgoYberia.PELIGRO))
        }
    }

    if (elegirHora) {
        SelectorHoraYberia(
            formulario.horaYberia,
            alAceptar = {
                formulario.horaYberia = it
                elegirHora = false
            },
            alCancelar = { elegirHora = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorHoraYberia(hora: LocalTime, alAceptar: (LocalTime) -> Unit, alCancelar: () -> Unit) {
    val paleta = LocalPaletaYberia.current
    val estado = rememberTimePickerState(hora.hour, hora.minute, is24Hour = false)
    var conTeclado by remember { mutableStateOf(false) }
    val colores = TimePickerDefaults.colors(
        selectorColor = paleta.acento,
        timeSelectorSelectedContainerColor = paleta.acentoSuave,
        timeSelectorSelectedContentColor = paleta.acento,
        clockDialColor = paleta.superficieSuave,
        timeSelectorUnselectedContainerColor = paleta.superficieSuave,
        periodSelectorSelectedContainerColor = paleta.acentoSuave,
        periodSelectorSelectedContentColor = paleta.acento
    )
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Hora de la primera toma") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (conTeclado) TimeInput(state = estado, colors = colores) else TimePicker(state = estado, colors = colores)
            }
        },
        confirmButton = { TextButton(onClick = { alAceptar(LocalTime.of(estado.hour, estado.minute)) }) { Text("Aceptar") } },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BotonIconoYberia({ conTeclado = !conTeclado }, if (conTeclado) "Elegir en el reloj" else "Escribir con el teclado") {
                    if (conTeclado) IconosYberia.Reloj(22.dp, paleta.textoSecundario) else IconosYberia.Teclado(22.dp)
                }
                TextButton(onClick = alCancelar) { Text("Cancelar") }
            }
        }
    )
}

@Composable
private fun OpcionYberia(texto: String, elegido: Boolean, alPulsar: () -> Unit) {
    val paleta = LocalPaletaYberia.current
    Box(
        Modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(if (elegido) paleta.acento else paleta.superficieSuave)
            .border(1.dp, if (elegido) paleta.acento else paleta.lineaSuave, CircleShape)
            .clickable(onClick = alPulsar)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        TextoYberia(texto, EstilosYberia.normal.copy(fontWeight = FontWeight.SemiBold), if (elegido) Color.White else paleta.textoPrincipal, lineas = 1)
    }
}

@Composable
private fun BotonCirculoYberia(simbolo: String, descripcion: String, habilitado: Boolean, alPulsar: () -> Unit) {
    val paleta = LocalPaletaYberia.current
    Box(
        Modifier
            .padding(4.dp)
            .heightIn(min = 44.dp)
            .width(44.dp)
            .clip(CircleShape)
            .background(if (habilitado) paleta.acentoSuave else paleta.superficieSuave)
            .clickable(enabled = habilitado, onClickLabel = descripcion, onClick = alPulsar),
        contentAlignment = Alignment.Center
    ) {
        TextoYberia(simbolo, EstilosYberia.h2, if (habilitado) paleta.acento else paleta.textoSecundario)
    }
}

@Composable
private fun CampoFormularioYberia(etiqueta: String, control: @Composable () -> Unit) {
    Spacer(Modifier.height(18.dp))
    TextoYberia(etiqueta, EstilosYberia.h4)
    Spacer(Modifier.height(8.dp))
    control()
}

@Composable
private fun AvisoPermisoNotificacionesYberia() {
    val contexto = LocalContext.current
    TarjetaAlertaYberia(
        NivelRiesgoYberia.PRECAUCION,
        "Las notificaciones están desactivadas",
        "Sin ellas FarmaGuard no puede avisarte a la hora de cada toma.",
        grande = false
    ) {
        BotonSecundarioYberia("Activar notificaciones", { PermisosYberia.abrirAjustesNotificaciones(contexto) }, pequeno = true)
    }
}

@Composable
private fun AgendaYberia(
    recordatorios: List<RecordatorioYberia>,
    servicio: RecordatorioYberiaService,
    ahora: LocalDateTime,
    alEditar: (RecordatorioYberia) -> Unit,
    alEliminar: (RecordatorioYberia) -> Unit
) {
    val paleta = LocalPaletaYberia.current
    val entradas = recordatorios
        .map { it to servicio.proximaToma(it, ahora) }
        .sortedWith(compareBy<Pair<RecordatorioYberia, LocalDateTime?>> { it.second ?: LocalDateTime.MAX }.thenBy { it.first.horaInicio })

    TarjetaYberia(fondo = paleta.acentoSuave, conBorde = false, relleno = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconosYberia.Reloj(24.dp)
            val proxima = servicio.proximaToma(ahora)
            TextoYberia(
                proxima?.let {
                    "Próxima toma: " + it.recordatorio.medicamento + ", " +
                        dia(it.cuando.toLocalDate(), ahora.toLocalDate()) + " a las " + it.cuando.format(HORA_YBERIA) +
                        " (" + it.recordatorio.momentoComida.etiqueta.lowercase() + ")"
                } ?: "No hay tomas programadas próximamente.",
                EstilosYberia.h4,
                paleta.acento,
                Modifier.weight(1f)
            )
        }
    }
    servicio.porTerminar(ahora.toLocalDate()).forEach { r ->
        Spacer(Modifier.height(10.dp))
        val dias = servicio.diasRestantes(r, ahora.toLocalDate())
        TarjetaAlertaYberia(
            NivelRiesgoYberia.PRECAUCION,
            if (dias == 1L) "Último día de " + r.medicamento else "Quedan $dias días de " + r.medicamento,
            "Revisa si te alcanzan las unidades. No suspendas ni alargues el tratamiento sin consultar a tu médico.",
            grande = false
        )
    }
    Spacer(Modifier.height(10.dp))
    if (entradas.isEmpty()) {
        TarjetaYberia(relleno = 20.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconosYberia.Reloj(34.dp)
                Column(Modifier.weight(1f)) {
                    TextoYberia("Aún no tienes recordatorios", EstilosYberia.h3)
                    Spacer(Modifier.height(4.dp))
                    TextoYberia(
                        "Toca «Nuevo recordatorio» abajo a la derecha. También puedes crearlos de golpe desde " +
                            "«Analizar» con «Agregar lista a Recordatorios».",
                        EstilosYberia.normal,
                        paleta.textoSecundario
                    )
                }
            }
        }
    }
    entradas.forEach { (r, proxima) ->
        TarjetaRecordatorioYberia(r, proxima, ahora, servicio, alEditar, alEliminar)
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun HistorialYberia(historial: List<TomaRegistradaYberia>, alMarcarTomada: (TomaRegistradaYberia) -> Unit) {
    val paleta = LocalPaletaYberia.current
    val tomadas = historial.count { it.estado == EstadoTomaYberia.TOMADA }
    val olvidadas = historial.count { it.estado == EstadoTomaYberia.OLVIDADA }
    TarjetaYberia(fondo = paleta.acentoSuave, conBorde = false, relleno = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconosYberia.Historial(24.dp, paleta.acento)
            Column(Modifier.weight(1f)) {
                TextoYberia("Últimos 7 días", EstilosYberia.h4, paleta.acento)
                TextoYberia(
                    "$tomadas " + (if (tomadas == 1) "toma cumplida" else "tomas cumplidas") +
                        " · $olvidadas " + (if (olvidadas == 1) "olvidada" else "olvidadas"),
                    EstilosYberia.normal
                )
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    if (historial.isEmpty()) {
        TextoYberia(
            "Aquí verás cada toma: las que marcaste con «Ya la tomé» y las que se pasaron sin marcar.",
            EstilosYberia.normal,
            paleta.textoSecundario,
            Modifier.padding(8.dp)
        )
    }
    historial.groupBy { it.programada.toLocalDate() }.forEach { (fecha, tomas) ->
        SeccionYberia(capitalizar(dia(fecha, LocalDate.now())))
        TarjetaYberia(relleno = 8.dp) {
            tomas.forEach { toma ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextoYberia(toma.programada.format(HORA_YBERIA), EstilosYberia.h4, paleta.textoSecundario, Modifier.width(78.dp))
                    TextoYberia(toma.medicamento, EstilosYberia.normal, modifier = Modifier.weight(1f))
                    val nivel = when (toma.estado) {
                        EstadoTomaYberia.TOMADA -> NivelRiesgoYberia.SEGURO
                        EstadoTomaYberia.OLVIDADA -> NivelRiesgoYberia.PELIGRO
                        else -> NivelRiesgoYberia.PRECAUCION
                    }
                    if (toma.estado == EstadoTomaYberia.TOMADA) {
                        InsigniaYberia(toma.estado.etiqueta, paleta.fondoNivel(nivel), paleta.textoNivel(nivel))
                    } else {
                        Box(Modifier.clip(CircleShape).clickable(onClickLabel = "Marcar como tomada") { alMarcarTomada(toma) }) {
                            InsigniaYberia(toma.estado.etiqueta + " · marcar", paleta.fondoNivel(nivel), paleta.textoNivel(nivel))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaRecordatorioYberia(
    r: RecordatorioYberia,
    proxima: LocalDateTime?,
    ahora: LocalDateTime,
    servicio: RecordatorioYberiaService,
    alEditar: (RecordatorioYberia) -> Unit,
    alEliminar: (RecordatorioYberia) -> Unit
) {
    val paleta = LocalPaletaYberia.current
    val terminado = servicio.fechaFin(r).isBefore(ahora.toLocalDate())
    val hora = proxima?.toLocalTime() ?: LocalTime.parse(r.horaInicio)
    val cuando = when {
        proxima != null -> capitalizar(dia(proxima.toLocalDate(), ahora.toLocalDate()))
        !r.activo -> "En pausa"
        terminado -> "Terminado"
        else -> "Sin tomas próximas"
    }
    TarjetaYberia(relleno = 16.dp, atenuada = !r.activo || terminado) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                TextoYberia(hora.format(HORA_YBERIA), EstilosYberia.h2, paleta.acento, lineas = 1)
                TextoYberia(cuando, EstilosYberia.pequeno, paleta.textoSecundario)
            }
            InterruptorYberia(r.activo) { activo -> r.id?.let { servicio.cambiarActivo(it, activo) } }
        }
        Spacer(Modifier.height(8.dp))
        TextoYberia(r.medicamento, EstilosYberia.h3)
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            InsigniaYberia(r.momentoComida.etiqueta, paleta.acentoSuave, paleta.acento)
            InsigniaYberia(frecuenciaTexto(r), paleta.superficieSuave, paleta.textoSecundario)
        }
        Spacer(Modifier.height(6.dp))
        val horario = servicio.horarios(r).joinToString(" · ") { it.format(HORA_YBERIA) }
        TextoYberia(
            if (r.semanal) "Toma: " + horario + " cada " + servicio.fechaInicio(r).format(DIA_SEMANA_YBERIA)
            else "Tomas: $horario",
            EstilosYberia.normal,
            paleta.textoSecundario
        )
        TextoYberia(vigencia(r, ahora.toLocalDate(), servicio), EstilosYberia.normal, paleta.textoSecundario)
        if (!r.notas.isNullOrBlank()) {
            TextoYberia("Nota: " + r.notas, EstilosYberia.normal)
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            BotonEnlaceYberia("Editar", { alEditar(r) }, icono = { IconosYberia.Editar(18.dp, paleta.acento) })
            Spacer(Modifier.width(8.dp))
            BotonEnlaceYberia("Eliminar", { alEliminar(r) }, icono = { IconosYberia.Eliminar(18.dp, paleta.acento) })
        }
    }
}

private fun vigencia(r: RecordatorioYberia, hoy: LocalDate, servicio: RecordatorioYberiaService): String {
    val inicio = servicio.fechaInicio(r)
    val fin = servicio.fechaFin(r)
    val rango = "Del " + inicio.format(FECHA_YBERIA) + " al " + fin.format(FECHA_YBERIA)
    if (fin.isBefore(hoy)) return "$rango · tratamiento terminado"
    if (r.semanal) {
        val desde = if (hoy.isBefore(inicio)) inicio else hoy
        val transcurridos = ChronoUnit.DAYS.between(inicio, desde)
        val siguiente = inicio.plusDays((transcurridos + 6) / 7 * 7)
        val tomas = if (siguiente.isAfter(fin)) 0 else ChronoUnit.DAYS.between(siguiente, fin) / 7 + 1
        return rango + " · " + if (tomas <= 1) "última toma" else "quedan $tomas tomas"
    }
    val dias = ChronoUnit.DAYS.between(if (hoy.isBefore(inicio)) inicio else hoy, fin) + 1
    return rango + " · " + if (dias == 1L) "último día" else "quedan $dias días"
}

private fun frecuenciaTexto(r: RecordatorioYberia): String = when {
    r.semanal -> "1 vez por semana"
    r.conComidas -> "Con cada comida"
    r.frecuenciaHoras == 24 -> "1 vez al día"
    r.frecuenciaHoras == 12 -> "2 veces al día"
    else -> "Cada " + r.frecuenciaHoras + " h"
}

fun dia(fecha: LocalDate, hoy: LocalDate): String = when (fecha) {
    hoy -> "hoy"
    hoy.plusDays(1) -> "mañana"
    hoy.minusDays(1) -> "ayer"
    else -> "el " + fecha.format(DIA_SEMANA_YBERIA) + " " + fecha.format(FECHA_YBERIA)
}

private fun capitalizar(texto: String): String {
    val sinArticulo = if (texto.startsWith("el ")) texto.substring(3) else texto
    return sinArticulo.replaceFirstChar { it.uppercase() }
}
