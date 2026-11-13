package pe.farmaguard.yberia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.MomentoComidaYberia
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import pe.farmaguard.yberia.servicio.MedicamentoYberiaService
import pe.farmaguard.yberia.servicio.RecordatorioYberiaService
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val HORA_ISO: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val DIA_SEMANA: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.forLanguageTag("es-PE"))
private const val SEMANAL = 168
private const val MAX_SEMANAS = 52
private const val REVISION_MS = 20_000L

private class FormularioYberia {
    var medicamento by mutableStateOf("")
    var momento by mutableStateOf(MomentoComidaYberia.DESPUES)
    var frecuencia by mutableIntStateOf(8)
    var hora by mutableStateOf(LocalTime.now().plusHours(1).truncatedTo(ChronoUnit.HOURS))
    var duracion by mutableIntStateOf(5)
    var notas by mutableStateOf("")
    var mensaje by mutableStateOf("")
    var enEdicion by mutableStateOf<RecordatorioYberia?>(null)
    var mostrarSugerencias by mutableStateOf(true)

    val semanal: Boolean get() = frecuencia == SEMANAL
    val maximoDuracion: Int get() = if (semanal) MAX_SEMANAS else 365

    fun cambiarFrecuencia(valor: Int) {
        val antes = semanal
        frecuencia = valor
        if (antes != semanal) duracion = if (semanal) 4 else 5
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
    val catalogo = remember { medicamentoYberiaService.listarTodos() }
    val formulario = remember { FormularioYberia() }
    var version by remember { mutableIntStateOf(0) }
    var ahora by remember { mutableStateOf(LocalDateTime.now()) }
    var porEliminar by remember { mutableStateOf<RecordatorioYberia?>(null) }
    val desplazamiento = rememberScrollState()
    val alcance = rememberCoroutineScope()

    DisposableEffect(recordatorioYberiaService) {
        val oyente: () -> Unit = { version++ }
        recordatorioYberiaService.alCambiar(oyente)
        onDispose { recordatorioYberiaService.quitarOyente(oyente) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(REVISION_MS)
            ahora = LocalDateTime.now()
        }
    }

    val recordatorios = remember(version, ahora) { recordatorioYberiaService.listar() }

    fun salirDeEdicion() {
        formulario.enEdicion = null
        formulario.medicamento = ""
        formulario.notas = ""
        formulario.mensaje = ""
        if (formulario.semanal) formulario.cambiarFrecuencia(8)
    }

    fun sugerirDesdeCatalogo(m: MedicamentoYberia) {
        formulario.momento = m.momentoComida
        if (RecordatorioYberiaService.esSemanal(m)) {
            formulario.cambiarFrecuencia(SEMANAL)
        } else {
            formulario.cambiarFrecuencia(RecordatorioYberiaService.frecuenciaPara(m.unidadesDiaHabitual))
            formulario.duracion = RecordatorioYberiaService.diasSugeridos(m)
        }
    }

    fun editar(r: RecordatorioYberia) {
        formulario.enEdicion = r
        formulario.medicamento = r.medicamento
        formulario.mostrarSugerencias = false
        formulario.momento = r.momentoComida
        formulario.cambiarFrecuencia(
            if (r.semanal) SEMANAL
            else RecordatorioYberiaService.FRECUENCIAS.firstOrNull { it >= r.frecuenciaHoras } ?: 24
        )
        val cantidad = if (r.semanal) (r.duracionDias - 1) / 7 + 1 else r.duracionDias
        formulario.duracion = cantidad.coerceAtMost(formulario.maximoDuracion)
        formulario.hora = LocalTime.parse(r.horaInicio)
        formulario.notas = r.notas ?: ""
        formulario.mensaje = ""
        alcance.launch { desplazamiento.animateScrollTo(0) }
    }

    fun guardar() {
        val nombre = formulario.medicamento.trim()
        val hora = formulario.hora.truncatedTo(ChronoUnit.MINUTES).format(HORA_ISO)
        val edicion = formulario.enEdicion
        val fechaInicio = edicion?.fechaInicio ?: LocalDate.now().toString()
        val recordatorioYberia = if (formulario.semanal) {
            RecordatorioYberia.cadaDias(
                nombre, 7, (formulario.duracion - 1) * 7 + 1, formulario.momento, hora, fechaInicio,
                formulario.notas.trim()
            )
        } else {
            RecordatorioYberia(
                medicamento = nombre,
                frecuenciaHoras = formulario.frecuencia,
                duracionDias = formulario.duracion,
                momentoComida = formulario.momento,
                horaInicio = hora,
                fechaInicio = fechaInicio,
                notas = formulario.notas.trim()
            )
        }
        try {
            if (edicion?.id != null) {
                recordatorioYberiaService.editar(edicion.id, recordatorioYberia)
            } else {
                recordatorioYberiaService.guardar(recordatorioYberia)
            }
        } catch (e: IllegalArgumentException) {
            formulario.mensaje = e.message ?: ""
            return
        }
        salirDeEdicion()
    }

    val columnaFormulario: @Composable () -> Unit = {
        FormularioRecordatorioYberia(
            formulario, catalogo, recordatorioYberiaService,
            alElegir = { m ->
                formulario.medicamento = m.nombre
                formulario.mostrarSugerencias = false
                sugerirDesdeCatalogo(m)
            },
            alGuardar = ::guardar,
            alCancelar = ::salirDeEdicion
        )
    }
    val columnaAgenda: @Composable () -> Unit = {
        AgendaYberia(recordatorios, recordatorioYberiaService, ahora, ::editar) { porEliminar = it }
    }

    if (amplio) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(Modifier.weight(0.4f).fillMaxHeight().verticalScroll(desplazamiento).padding(vertical = 6.dp)) {
                columnaFormulario()
            }
            Column(Modifier.weight(0.6f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
                columnaAgenda()
            }
        }
    } else {
        Column(Modifier.fillMaxWidth().verticalScroll(desplazamiento).padding(horizontal = 14.dp, vertical = 6.dp)) {
            columnaFormulario()
            Spacer(Modifier.height(18.dp))
            columnaAgenda()
            Spacer(Modifier.height(16.dp))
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
                    if (formulario.enEdicion?.id == r.id) salirDeEdicion()
                    r.id?.let { recordatorioYberiaService.eliminar(it) }
                }) { Text("Sí") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("No") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    val edicion = formulario.enEdicion
    val inicio = edicion?.let { recordatorioYberiaService.fechaInicio(it) }

    TarjetaYberia(relleno = 20.dp) {
        TextoYberia(if (edicion != null) "Editar recordatorio" else "Nuevo recordatorio", EstilosYberia.h2)
        Spacer(Modifier.height(2.dp))
        TextoYberia(
            "Te avisaremos a la hora de cada toma con una notificación en tu celular.",
            EstilosYberia.normal,
            paleta.textoSecundario
        )

        CampoFormularioYberia("¿Qué medicamento?") {
            CampoBusquedaYberia(
                texto = formulario.medicamento,
                alCambiar = {
                    formulario.medicamento = it
                    formulario.mostrarSugerencias = true
                },
                catalogo = catalogo,
                ayuda = "Busca en el catálogo o escribe el nombre",
                alElegir = alElegir,
                mostrarSugerencias = formulario.mostrarSugerencias
            )
        }
        CampoFormularioYberia("¿Cuándo, respecto a la comida?") {
            SegmentadoYberia(
                MomentoComidaYberia.entries, formulario.momento, ::textoMomento, { formulario.momento = it },
                Modifier.fillMaxWidth()
            )
        }
        CampoFormularioYberia("¿Con qué frecuencia?") {
            SegmentadoYberia(
                listOf(4, 6, 8, 12, 24, SEMANAL), formulario.frecuencia,
                { if (it == SEMANAL) "Semanal" else if (it == 24) "1 al día" else "$it h" },
                { formulario.cambiarFrecuencia(it) },
                Modifier.fillMaxWidth(),
                PaddingValues(horizontal = 1.dp, vertical = 8.dp)
            )
        }
        if (formulario.semanal) {
            Spacer(Modifier.height(4.dp))
            val dia = (inicio ?: LocalDate.now()).format(DIA_SEMANA)
            TextoYberia(
                if (edicion != null) "Una sola toma cada $dia." else "Una sola toma cada $dia, empezando hoy.",
                EstilosYberia.pequeno,
                paleta.textoSecundario
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                TextoYberia(
                    if (inicio == null || inicio == LocalDate.now()) "Primera toma (hoy)"
                    else "Primera toma (" + inicio.format(FECHA) + ")",
                    EstilosYberia.h4
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .clip(RoundedCornerShape(EstilosYberia.ARCO))
                        .background(paleta.superficie)
                        .border(1.dp, paleta.lineaSuave, RoundedCornerShape(EstilosYberia.ARCO))
                        .clickable { elegirHora = true },
                    contentAlignment = Alignment.Center
                ) {
                    TextoYberia(formulario.hora.format(HORA_ISO), EstilosYberia.h3)
                }
            }
            Column(Modifier.weight(1f)) {
                TextoYberia(if (formulario.semanal) "Durante (semanas)" else "Durante (días)", EstilosYberia.h4)
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .background(paleta.superficie, RoundedCornerShape(EstilosYberia.ARCO))
                        .border(1.dp, paleta.lineaSuave, RoundedCornerShape(EstilosYberia.ARCO)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BotonIconoYberia(
                        { formulario.duracion = (formulario.duracion - 1).coerceAtLeast(1) },
                        "Menos",
                        habilitado = formulario.duracion > 1
                    ) { IconosYberia.Menos(12.dp) }
                    TextoYberia(
                        formulario.duracion.toString(), EstilosYberia.h3,
                        modifier = Modifier.weight(1f), alineacion = TextAlign.Center
                    )
                    BotonIconoYberia(
                        { formulario.duracion = (formulario.duracion + 1).coerceAtMost(formulario.maximoDuracion) },
                        "Más",
                        habilitado = formulario.duracion < formulario.maximoDuracion
                    ) { IconosYberia.Mas(12.dp, paleta.textoPrincipal) }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            TextoYberia("Rápido:", EstilosYberia.pequeno, paleta.textoSecundario)
            listOf(LocalTime.of(8, 0), LocalTime.of(13, 0), LocalTime.of(20, 0)).forEach { hora ->
                BotonSecundarioYberia(hora.format(HORA), { formulario.hora = hora }, pequeno = true)
            }
        }

        CampoFormularioYberia("Notas (opcional)") {
            CampoTextoYberia(
                valor = formulario.notas,
                alCambiar = { formulario.notas = it },
                ayuda = "Ej.: con un vaso de agua, no manejar",
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonPrimarioYberia(
                if (edicion != null) "Guardar cambios" else "Guardar recordatorio",
                alGuardar,
                Modifier.weight(1f),
                conMas = true
            )
            if (edicion != null) BotonSecundarioYberia("Cancelar", alCancelar)
        }
        if (formulario.mensaje.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            TextoYberia(formulario.mensaje, EstilosYberia.pequeno, paleta.textoNivel(NivelRiesgoYberia.PELIGRO))
        }
    }

    if (elegirHora) {
        val estadoHora = rememberTimePickerState(formulario.hora.hour, formulario.hora.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { elegirHora = false },
            title = { Text("Primera toma") },
            text = {
                TimePicker(
                    state = estadoHora,
                    colors = TimePickerDefaults.colors(
                        selectorColor = paleta.acento,
                        timeSelectorSelectedContainerColor = paleta.acentoSuave,
                        timeSelectorSelectedContentColor = paleta.acento,
                        clockDialColor = paleta.superficieSuave,
                        timeSelectorUnselectedContainerColor = paleta.superficieSuave
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    formulario.hora = LocalTime.of(estadoHora.hour, estadoHora.minute)
                    elegirHora = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { elegirHora = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun CampoFormularioYberia(etiqueta: String, control: @Composable () -> Unit) {
    Spacer(Modifier.height(16.dp))
    TextoYberia(etiqueta, EstilosYberia.h4)
    Spacer(Modifier.height(6.dp))
    control()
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

    EncabezadoYberia("Mi agenda", "Tus medicamentos ordenados por la próxima toma.")
    TarjetaYberia(fondo = paleta.acentoSuave, conBorde = false, relleno = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconosYberia.Reloj(22.dp)
            val proxima = servicio.proximaToma(ahora)
            TextoYberia(
                proxima?.let {
                    "Próxima toma: " + it.recordatorio.medicamento + ", " +
                        dia(it.cuando.toLocalDate(), ahora.toLocalDate()) + " a las " + it.cuando.format(HORA) +
                        " (" + it.recordatorio.momentoComida.etiqueta.lowercase() + ")"
                } ?: "No hay tomas programadas próximamente.",
                EstilosYberia.h4,
                paleta.acento,
                Modifier.weight(1f)
            )
        }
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
                        "Crea uno con el formulario: elige el medicamento, la hora de la primera toma " +
                            "y si va antes, durante o después de comer.",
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
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.width(92.dp)) {
                TextoYberia(hora.format(HORA), EstilosYberia.h2, paleta.acento, lineas = 1)
                TextoYberia(cuando, EstilosYberia.pequeno, paleta.textoSecundario)
            }
            Column(Modifier.weight(1f)) {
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
                val horario = servicio.horarios(r).joinToString(" · ") { it.format(HORA) }
                TextoYberia(
                    if (r.semanal) "Toma: " + horario + " cada " + servicio.fechaInicio(r).format(DIA_SEMANA)
                    else "Tomas: $horario",
                    EstilosYberia.normal,
                    paleta.textoSecundario
                )
                TextoYberia(vigencia(r, ahora.toLocalDate(), servicio), EstilosYberia.normal, paleta.textoSecundario)
                if (!r.notas.isNullOrBlank()) {
                    TextoYberia("Nota: " + r.notas, EstilosYberia.normal)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                InterruptorYberia(r.activo) { activo -> r.id?.let { servicio.cambiarActivo(it, activo) } }
                Spacer(Modifier.height(8.dp))
                BotonIconoYberia({ alEditar(r) }, "Editar recordatorio") { IconosYberia.Editar(20.dp) }
                BotonIconoYberia({ alEliminar(r) }, "Eliminar recordatorio") { IconosYberia.Eliminar(20.dp) }
            }
        }
    }
}

private fun vigencia(r: RecordatorioYberia, hoy: LocalDate, servicio: RecordatorioYberiaService): String {
    val inicio = servicio.fechaInicio(r)
    val fin = servicio.fechaFin(r)
    val rango = "Del " + inicio.format(FECHA) + " al " + fin.format(FECHA)
    if (fin.isBefore(hoy)) return "$rango · tratamiento terminado"
    if (r.semanal) {
        val desde = if (hoy.isBefore(inicio)) inicio else hoy
        val transcurridos = ChronoUnit.DAYS.between(inicio, desde)
        val siguiente = inicio.plusDays((transcurridos + 6) / 7 * 7)
        val tomas = if (siguiente.isAfter(fin)) 0 else ChronoUnit.DAYS.between(siguiente, fin) / 7 + 1
        return rango + " · " + if (tomas <= 1) "última toma" else "quedan $tomas tomas"
    }
    val dias = ChronoUnit.DAYS.between(hoy, fin) + 1
    return rango + " · " + if (dias == 1L) "último día" else "quedan $dias días"
}

private fun frecuenciaTexto(r: RecordatorioYberia): String = when {
    r.semanal -> "1 vez por semana"
    r.frecuenciaHoras == 24 -> "1 vez al día"
    else -> "Cada " + r.frecuenciaHoras + " h"
}

fun dia(fecha: LocalDate, hoy: LocalDate): String = when (fecha) {
    hoy -> "hoy"
    hoy.plusDays(1) -> "mañana"
    else -> "el " + fecha.format(DIA_SEMANA) + " " + fecha.format(FECHA)
}

private fun capitalizar(texto: String): String {
    val sinArticulo = if (texto.startsWith("el ")) texto.substring(3) else texto
    return sinArticulo.replaceFirstChar { it.uppercase() }
}
