package pe.farmaguard.yberia.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import pe.farmaguard.yberia.servicio.BotiquinYberiaService
import pe.farmaguard.yberia.servicio.CompatibilidadYberiaService
import pe.farmaguard.yberia.servicio.ItemCompraYberia
import pe.farmaguard.yberia.servicio.MedicamentoYberiaService
import pe.farmaguard.yberia.servicio.RecordatorioYberiaService
import pe.farmaguard.yberia.servicio.ResultadoAnalisisYberia
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class EstadoAnalisisYberia {
    val items = mutableStateListOf<ItemCompraYberia>()
    val noReconocidos = mutableStateListOf<String>()
    var textoBuscador by mutableStateOf("")
    var mensajeBuscador by mutableStateOf("")
    var textoLista by mutableStateOf("")
    var listaVisible by mutableStateOf(false)
}

private val HORA_ANALISIS: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

@Composable
fun AnalisisPantallaYberia(
    estado: EstadoAnalisisYberia,
    medicamentoYberiaService: MedicamentoYberiaService,
    compatibilidadYberiaService: CompatibilidadYberiaService,
    recordatorioYberiaService: RecordatorioYberiaService,
    botiquinYberiaService: BotiquinYberiaService,
    amplio: Boolean,
    irARecordatorios: () -> Unit
) {
    val contexto = LocalContext.current
    val catalogo = remember { medicamentoYberiaService.listarTodos() }
    var botiquin by remember { mutableStateOf(botiquinYberiaService.listar()) }
    var compararBotiquin by remember { mutableStateOf(PreferenciasYberia.compararBotiquin(contexto)) }
    DisposableEffect(botiquinYberiaService) {
        val oyente: () -> Unit = { botiquin = botiquinYberiaService.listar() }
        botiquinYberiaService.alCambiar(oyente)
        onDispose { botiquinYberiaService.quitarOyente(oyente) }
    }
    val delBotiquin = if (compararBotiquin && estado.items.isNotEmpty()) {
        botiquin.filter { m -> estado.items.none { it.medicamento == m } }
    } else {
        emptyList()
    }
    val resultado = remember(estado.items.toList(), estado.noReconocidos.toList(), delBotiquin) {
        if (estado.items.isEmpty() && estado.noReconocidos.isEmpty()) {
            null
        } else {
            compatibilidadYberiaService.analizar(estado.items.toList(), estado.noReconocidos.toList(), delBotiquin)
        }
    }
    var confirmarPeligro by remember { mutableStateOf(false) }
    var mensajeCreados by remember { mutableStateOf<String?>(null) }

    fun agregar(m: MedicamentoYberia) {
        if (estado.items.any { it.medicamento == m }) {
            estado.mensajeBuscador = m.nombre + " ya está en tu compra."
            return
        }
        estado.items += ItemCompraYberia.conDosisHabitual(m)
    }

    fun agregarDesdeTexto() {
        val texto = estado.textoBuscador.trim()
        if (texto.isEmpty()) return
        val m = medicamentoYberiaService.buscar(texto)
        if (m != null) {
            agregar(m)
            estado.textoBuscador = ""
        } else {
            estado.mensajeBuscador = "No encontramos \"$texto\". Revisa el nombre o prueba con el componente."
        }
    }

    fun agregarLista() {
        if (estado.textoLista.isBlank()) return
        val interpretacion = medicamentoYberiaService.interpretarLista(estado.textoLista)
        interpretacion.encontrados
            .filter { m -> estado.items.none { it.medicamento == m } }
            .forEach { estado.items += ItemCompraYberia.conDosisHabitual(it) }
        interpretacion.noReconocidos
            .filter { it !in estado.noReconocidos }
            .forEach { estado.noReconocidos += it }
        estado.textoLista = ""
    }

    fun crearRecordatorios() {
        val creados = recordatorioYberiaService.agregarAutomaticos(estado.items.toList(), LocalDateTime.now())
        val mensaje = StringBuilder()
        if (creados.creados.isEmpty()) {
            mensaje.append("No se creó ningún recordatorio nuevo.\n")
        } else {
            mensaje.append(
                if (creados.creados.size == 1) "Se creó 1 recordatorio:\n"
                else "Se crearon " + creados.creados.size + " recordatorios:\n"
            )
            for (r in creados.creados) {
                mensaje.append("  • ").append(r.medicamento).append(": ")
                    .append(
                        when {
                            r.semanal -> "1 vez por semana"
                            r.conComidas -> "con cada comida (desayuno, almuerzo y cena)"
                            r.frecuenciaHoras == 24 -> "1 vez al día"
                            else -> "cada " + r.frecuenciaHoras + " h"
                        }
                    )
                    .append(", primera toma ").append(primeraToma(r)).append('\n')
            }
        }
        if (creados.omitidos.isNotEmpty()) {
            mensaje.append("\nYa tenían un recordatorio activo: ").append(creados.omitidos.joinToString(", ")).append('\n')
        }
        if (estado.noReconocidos.isNotEmpty()) {
            mensaje.append("\nNo están en el catálogo (agrégalos a mano): ")
                .append(estado.noReconocidos.joinToString(", ")).append('\n')
        }
        mensaje.append("\nPuedes editarlos cuando quieras en la pestaña Recordatorios.")
        mensajeCreados = mensaje.toString()
    }

    fun alPulsarRecordatorios() {
        if (resultado?.nivelGeneral == NivelRiesgoYberia.PELIGRO) {
            confirmarPeligro = true
        } else {
            crearRecordatorios()
        }
    }

    val izquierda: @Composable () -> Unit = {
        TarjetaBuscadorYberia(estado, catalogo, ::agregar, ::agregarDesdeTexto, ::agregarLista)
        Spacer(Modifier.height(10.dp))
        TarjetaCompraYberia(estado, ::alPulsarRecordatorios)
        Spacer(Modifier.height(10.dp))
        TarjetaBotiquinYberia(
            botiquin, catalogo, compararBotiquin,
            alCambiarComparar = {
                compararBotiquin = it
                PreferenciasYberia.guardarCompararBotiquin(contexto, it)
            },
            alAgregar = { botiquinYberiaService.agregar(it) },
            alQuitar = { botiquinYberiaService.quitar(it) }
        )
    }
    val derecha: @Composable () -> Unit = {
        EncabezadoYberia("Resultado del análisis", "Se actualiza al instante al agregar o quitar productos.")
        Spacer(Modifier.height(4.dp))
        if (resultado == null) BienvenidaYberia() else ResultadoYberia(resultado, delBotiquin) { compartirPorWhatsApp(contexto, textoParaCompartir(resultado, delBotiquin)) }
    }

    if (amplio) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(Modifier.weight(0.42f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
                izquierda()
            }
            val desplazamiento = rememberScrollState()
            LaunchedEffect(resultado) { desplazamiento.scrollTo(0) }
            Column(Modifier.weight(0.58f).fillMaxHeight().verticalScroll(desplazamiento).padding(vertical = 6.dp)) {
                derecha()
                Spacer(Modifier.height(16.dp))
            }
        }
    } else {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp)) {
            izquierda()
            Spacer(Modifier.height(18.dp))
            derecha()
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmarPeligro) {
        AlertDialog(
            onDismissRequest = { confirmarPeligro = false },
            title = { Text("Agregar lista a Recordatorios") },
            text = {
                Text(
                    "El análisis encontró alertas importantes en esta lista.\n" +
                        "Revisa las alertas o consulta antes de tomarlos juntos.\n\n" +
                        "¿Crear los recordatorios de todos modos?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarPeligro = false
                    crearRecordatorios()
                }) { Text("Sí") }
            },
            dismissButton = { TextButton(onClick = { confirmarPeligro = false }) { Text("No") } }
        )
    }

    mensajeCreados?.let { mensaje ->
        AlertDialog(
            onDismissRequest = { mensajeCreados = null },
            title = { Text("Agregar lista a Recordatorios") },
            text = { Text(mensaje) },
            confirmButton = {
                TextButton(onClick = {
                    mensajeCreados = null
                    irARecordatorios()
                }) { Text("Ver recordatorios") }
            },
            dismissButton = { TextButton(onClick = { mensajeCreados = null }) { Text("Seguir aquí") } }
        )
    }
}

private fun primeraToma(r: RecordatorioYberia): String {
    val fecha = LocalDate.parse(r.fechaInicio)
    val hora = LocalTime.parse(r.horaInicio).format(HORA_ANALISIS)
    val dia = when (fecha) {
        LocalDate.now() -> "hoy"
        LocalDate.now().plusDays(1) -> "mañana"
        else -> fecha.toString()
    }
    return dia + " a las " + hora + " (" + r.momentoComida.etiqueta.lowercase() + ")"
}

@Composable
private fun TarjetaBuscadorYberia(
    estado: EstadoAnalisisYberia,
    catalogo: List<MedicamentoYberia>,
    agregar: (MedicamentoYberia) -> Unit,
    agregarDesdeTexto: () -> Unit,
    agregarLista: () -> Unit
) {
    val paleta = LocalPaletaYberia.current
    TarjetaYberia {
        TextoYberia("¿Qué te están ofreciendo?", EstilosYberia.h3)
        Spacer(Modifier.height(2.dp))
        TextoYberia("Escribe el nombre comercial o genérico y elige de la lista.", EstilosYberia.pequeno, paleta.textoSecundario)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Top) {
            CampoBusquedaYberia(
                texto = estado.textoBuscador,
                alCambiar = {
                    estado.textoBuscador = it
                    estado.mensajeBuscador = ""
                },
                catalogo = catalogo,
                ayuda = "Busca: Panadol, Apronax...",
                alElegir = {
                    agregar(it)
                    estado.textoBuscador = ""
                },
                alConfirmar = agregarDesdeTexto,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            BotonPrimarioYberia("Agregar", agregarDesdeTexto, conMas = true)
        }
        if (estado.mensajeBuscador.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            TextoYberia(estado.mensajeBuscador, EstilosYberia.pequeno, paleta.textoNivel(NivelRiesgoYberia.PELIGRO))
        }
        Spacer(Modifier.height(4.dp))
        BotonEnlaceYberia(
            if (estado.listaVisible) "Ocultar lista" else "Pegar una lista o receta",
            { estado.listaVisible = !estado.listaVisible },
            icono = { IconosYberia.Mas(12.dp, paleta.acento) }
        )
        if (estado.listaVisible) {
            CampoTextoYberia(
                valor = estado.textoLista,
                alCambiar = { estado.textoLista = it },
                ayuda = "Un producto por línea o separados por comas.\nEj.: Panadol x2, Apronax 550, amoxicilina",
                modifier = Modifier.fillMaxWidth(),
                unaLinea = false,
                lineasMinimas = 4,
                accionTeclado = ImeAction.Default
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                BotonSecundarioYberia("Agregar todos", agregarLista)
            }
        }
    }
}

@Composable
private fun TarjetaCompraYberia(estado: EstadoAnalisisYberia, alPulsarRecordatorios: () -> Unit) {
    val paleta = LocalPaletaYberia.current
    val total = estado.items.size + estado.noReconocidos.size
    TarjetaYberia {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextoYberia("Tu compra", EstilosYberia.h3, modifier = Modifier.weight(1f))
            InsigniaYberia(total.toString() + if (total == 1) " producto" else " productos", paleta.superficieSuave, paleta.textoSecundario)
        }
        Spacer(Modifier.height(8.dp))
        if (total == 0) {
            TextoYberia(
                "Aún no agregaste productos.\nBúscalos arriba para empezar.",
                EstilosYberia.normal,
                paleta.textoSecundario,
                Modifier.fillMaxWidth().padding(vertical = 28.dp),
                alineacion = TextAlign.Center
            )
        }
        estado.items.toList().forEach { item -> FilaCompraYberia(estado, item) }
        estado.noReconocidos.toList().forEach { nombre ->
            FilaYberia(
                icono = { IconosYberia.Nivel(NivelRiesgoYberia.PRECAUCION, 30.dp) },
                titulo = nombre,
                subtitulo = "No está en el catálogo: no se puede evaluar"
            ) {
                BotonIconoYberia({ estado.noReconocidos.remove(nombre) }, "Quitar de la compra") {
                    IconosYberia.Eliminar(18.dp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BotonEnlaceYberia("Vaciar lista", {
                estado.items.clear()
                estado.noReconocidos.clear()
            }, icono = { IconosYberia.Eliminar(16.dp) })
            Spacer(Modifier.weight(1f))
        }
        if (estado.items.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            BotonPrimarioYberia(
                "Agregar lista a Recordatorios",
                alPulsarRecordatorios,
                Modifier.fillMaxWidth(),
                conMas = true
            )
            Spacer(Modifier.height(4.dp))
            TextoYberia(
                "Crea un recordatorio por producto con la frecuencia, duración y momento de comida del catálogo. " +
                    "Luego puedes editarlos.",
                EstilosYberia.pequeno,
                paleta.textoSecundario
            )
        }
    }
}

@Composable
private fun FilaCompraYberia(estado: EstadoAnalisisYberia, item: ItemCompraYberia) {
    val paleta = LocalPaletaYberia.current
    val m = item.medicamento
    fun cambiar(delta: Int) {
        val indice = estado.items.indexOfFirst { it.medicamento == m }
        if (indice >= 0) {
            estado.items[indice] = ItemCompraYberia(m, (item.unidadesDia + delta).coerceIn(1, 24))
        }
    }
    FilaYberia(
        icono = { IconosYberia.Avatar(m.nombre, 36.dp) },
        titulo = m.nombre,
        subtitulo = m.principioActivo + " · " + m.concentracion,
        debajo = {
            Row(
                Modifier.background(paleta.superficieSuave, CircleShape).padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BotonIconoYberia({ cambiar(-1) }, "Una unidad menos al día", habilitado = item.unidadesDia > 1) {
                    IconosYberia.Menos(12.dp)
                }
                TextoYberia(
                    item.unidadesDia.toString() + " / día",
                    EstilosYberia.pequeno,
                    modifier = Modifier.width(52.dp),
                    alineacion = TextAlign.Center
                )
                BotonIconoYberia({ cambiar(1) }, "Una unidad más al día") {
                    IconosYberia.Mas(12.dp, paleta.textoPrincipal)
                }
            }
        }
    ) {
        BotonIconoYberia({ estado.items.removeAll { it.medicamento == m } }, "Quitar de la compra") {
            IconosYberia.Eliminar(18.dp)
        }
    }
}

@Composable
private fun FilaYberia(
    icono: @Composable () -> Unit,
    titulo: String,
    subtitulo: String,
    debajo: (@Composable () -> Unit)? = null,
    acciones: @Composable () -> Unit
) {
    val paleta = LocalPaletaYberia.current
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icono()
            Column(Modifier.weight(1f)) {
                TextoYberia(titulo, EstilosYberia.h4)
                Spacer(Modifier.height(1.dp))
                TextoYberia(subtitulo, EstilosYberia.pequeno, paleta.textoSecundario)
                if (debajo != null) {
                    Spacer(Modifier.height(6.dp))
                    debajo()
                }
            }
            acciones()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(paleta.lineaSuave))
    }
}

@Composable
private fun BienvenidaYberia() {
    val paleta = LocalPaletaYberia.current
    TarjetaYberia(relleno = 22.dp) {
        TextoYberia("¿Te ofrecen varios medicamentos?", EstilosYberia.h2)
        Spacer(Modifier.height(6.dp))
        TextoYberia("Agrégalos arriba. FarmaGuard revisará al instante:", EstilosYberia.normal, paleta.textoSecundario)
        Spacer(Modifier.height(12.dp))
        listOf(
            "Si dos productos tienen el mismo componente con distinto nombre (Paracetamol y Panadol).",
            "Si hay interacciones peligrosas entre ellos.",
            "Si la dosis diaria total supera lo recomendado.",
            "Si te ofrecen productos con receta, muy concentrados o innecesarios."
        ).forEach { punto ->
            FilaIconoYberia({ IconosYberia.Check(20.dp) }) {
                TextoYberia(punto, EstilosYberia.normal, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(12.dp))
        TextoYberia("Cómo leer el resultado", EstilosYberia.h4)
        Spacer(Modifier.height(8.dp))
        LeyendaYberia(NivelRiesgoYberia.SEGURO, "Seguro", "No encontramos problemas.")
        LeyendaYberia(NivelRiesgoYberia.PRECAUCION, "Precaución", "Consulta antes de comprar o tomar.")
        LeyendaYberia(
            NivelRiesgoYberia.PELIGRO, "Incompatible o redundante",
            "No deberían tomarse juntos o estás pagando dos veces por lo mismo."
        )
    }
}

@Composable
private fun LeyendaYberia(nivel: NivelRiesgoYberia, titulo: String, descripcion: String) {
    val paleta = LocalPaletaYberia.current
    FilaIconoYberia({ IconosYberia.Nivel(nivel, 26.dp) }) {
        Column(Modifier.weight(1f)) {
            TextoYberia(titulo, EstilosYberia.h4, paleta.textoNivel(nivel))
            TextoYberia(descripcion, EstilosYberia.normal, paleta.textoSecundario)
        }
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun ResultadoYberia(resultado: ResultadoAnalisisYberia, delBotiquin: List<MedicamentoYberia>, alCompartir: () -> Unit) {
    val paleta = LocalPaletaYberia.current
    val alertas = resultado.alertas.size
    val (titulo, detalle) = when (resultado.nivelGeneral) {
        NivelRiesgoYberia.SEGURO -> "Compra sin alertas" to
            "No encontramos interacciones, duplicidades ni dosis excesivas. " +
            "Igual sigue las indicaciones del empaque o de tu médico."
        NivelRiesgoYberia.PRECAUCION -> "Revisa antes de comprar" to
            "Hay puntos que conviene consultar con el químico farmacéutico o con tu médico."
        NivelRiesgoYberia.PELIGRO -> "No compres esta combinación así" to
            "Hay medicamentos que no deberían tomarse juntos, productos que repiten el mismo " +
            "componente o una dosis diaria excesiva."
    }
    TarjetaAlertaYberia(resultado.nivelGeneral, titulo, detalle, grande = true) {
        TextoYberia(
            resultado.items.size.toString() + " productos analizados · " + alertas +
                if (alertas == 1) " alerta" else " alertas",
            EstilosYberia.pequeno,
            paleta.textoSecundario
        )
        if (delBotiquin.isNotEmpty()) {
            TextoYberia(
                "Incluye tu botiquín: " + delBotiquin.joinToString(", ") { it.nombre },
                EstilosYberia.pequeno,
                paleta.textoSecundario
            )
        }
        Spacer(Modifier.height(10.dp))
        BotonSecundarioYberia("Compartir por WhatsApp", alCompartir, Modifier.fillMaxWidth())
    }
    if (alertas > 0) {
        SeccionYberia("Alertas encontradas")
        resultado.alertas.forEach {
            TarjetaAlertaYberia(it.nivel, it.titulo, it.detalle, grande = false)
            Spacer(Modifier.height(8.dp))
        }
    }
    if (resultado.items.isNotEmpty()) {
        SeccionYberia("¿Para qué sirve cada uno?")
        resultado.items.forEach {
            FichaMedicamentoYberia(it.medicamento, grande = false)
            Spacer(Modifier.height(8.dp))
        }
    }
    Spacer(Modifier.height(10.dp))
    TextoYberia(EstilosYberia.AVISO_LEGAL, EstilosYberia.pequeno, paleta.textoSecundario, Modifier.padding(horizontal = 8.dp))
}

@Composable
private fun TarjetaBotiquinYberia(
    botiquin: List<MedicamentoYberia>,
    catalogo: List<MedicamentoYberia>,
    comparar: Boolean,
    alCambiarComparar: (Boolean) -> Unit,
    alAgregar: (MedicamentoYberia) -> Unit,
    alQuitar: (MedicamentoYberia) -> Unit
) {
    val paleta = LocalPaletaYberia.current
    var texto by remember { mutableStateOf("") }
    TarjetaYberia {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconosYberia.Botiquin(26.dp)
            Column(Modifier.weight(1f)) {
                TextoYberia("Mi botiquín", EstilosYberia.h3)
                TextoYberia("Lo que ya tomas. Se compara con lo que te ofrecen.", EstilosYberia.pequeno, paleta.textoSecundario)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextoYberia("Comparar mi compra con mi botiquín", EstilosYberia.normal, modifier = Modifier.weight(1f))
            InterruptorYberia(comparar, alCambiarComparar)
        }
        Spacer(Modifier.height(10.dp))
        if (botiquin.isEmpty()) {
            TextoYberia(
                "Aún no guardaste medicamentos. Agrega los que tomas a diario (por ejemplo, para la presión o la diabetes).",
                EstilosYberia.normal,
                paleta.textoSecundario
            )
        }
        botiquin.forEach { m ->
            FilaYberia(
                icono = { IconosYberia.Avatar(m.nombre, 32.dp) },
                titulo = m.nombre,
                subtitulo = m.principioActivo
            ) {
                BotonIconoYberia({ alQuitar(m) }, "Quitar de mi botiquín") { IconosYberia.Eliminar(18.dp) }
            }
        }
        Spacer(Modifier.height(10.dp))
        CampoBusquedaYberia(
            texto = texto,
            alCambiar = { texto = it },
            catalogo = catalogo,
            ayuda = "Agregar al botiquín: Losartán, Metformina...",
            alElegir = {
                alAgregar(it)
                texto = ""
            }
        )
    }
}

private fun textoParaCompartir(resultado: ResultadoAnalisisYberia, delBotiquin: List<MedicamentoYberia>): String {
    val texto = StringBuilder("FarmaGuard · Resultado del análisis\n\n")
    texto.append("Productos: ").append(resultado.items.joinToString(", ") { it.medicamento.nombre }).append("\n")
    if (delBotiquin.isNotEmpty()) {
        texto.append("(incluye mi botiquín: ").append(delBotiquin.joinToString(", ") { it.nombre }).append(")\n")
    }
    texto.append("Resultado: ").append(resultado.nivelGeneral.etiqueta).append("\n")
    resultado.alertas.forEach { texto.append("\n• ").append(it.titulo).append(": ").append(it.detalle).append("\n") }
    if (resultado.alertas.isEmpty()) texto.append("\nNo se encontraron alertas.\n")
    texto.append("\n").append(EstilosYberia.AVISO_LEGAL)
    return texto.toString()
}

private fun compartirPorWhatsApp(contexto: Context, texto: String) {
    val intencion = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    try {
        contexto.startActivity(Intent(intencion).setPackage("com.whatsapp"))
    } catch (e: ActivityNotFoundException) {
        contexto.startActivity(Intent.createChooser(intencion, "Compartir resultado"))
    }
}
