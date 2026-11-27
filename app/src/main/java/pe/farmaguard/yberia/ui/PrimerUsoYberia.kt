package pe.farmaguard.yberia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia

private data class SeccionTextoYberia(val tituloYberia: String, val textoYberia: String)

private val TERMINOS_YBERIA = listOf(
    SeccionTextoYberia(
        "1. Qué es FarmaGuard",
        "FarmaGuard es una guía para comprar medicamentos de forma informada. Revisa si lo que te ofrecen está " +
            "repetido con otro nombre, si hay combinaciones peligrosas o si la dosis diaria es demasiado alta, y te " +
            "recuerda la hora de cada toma.\n\nFarmaGuard NO reemplaza la opinión de un médico certificado ni de un " +
            "químico farmacéutico. No diagnostica enfermedades, no receta y no indica tratamientos."
    ),
    SeccionTextoYberia(
        "2. La información de medicamentos",
        "• Es orientativa y está pensada para adultos.\n" +
            "• Las composiciones de las marcas son referenciales: verifica siempre el empaque y el registro sanitario (DIGEMID).\n" +
            "• Que no aparezca una alerta no garantiza que una combinación sea segura: el catálogo no tiene todos los medicamentos ni todas las interacciones.\n" +
            "• Si es para un niño, estás embarazada, das de lactar, eres adulto mayor o tienes una enfermedad del riñón, hígado o corazón, consulta siempre antes de tomar cualquier medicamento.\n" +
            "• No cambies, suspendas ni dupliques un tratamiento indicado por tu médico por lo que diga esta aplicación."
    ),
    SeccionTextoYberia(
        "3. Política de privacidad: tus datos se quedan en tu celular",
        "FarmaGuard guarda solo lo que tú escribes: tus recordatorios, el historial de tomas, tu botiquín y tus " +
            "preferencias (tema, letra grande).\n\n" +
            "• Todo se guarda únicamente en la memoria de este celular.\n" +
            "• La app no tiene permiso de internet: no envía tus datos a ningún servidor, empresa ni persona.\n" +
            "• No hay cuentas, publicidad ni estadísticas de uso.\n" +
            "• La copia de seguridad en la nube está desactivada para esta app.\n" +
            "• Solo sale información de tu celular cuando tú tocas «Compartir por WhatsApp», y únicamente el texto que ves."
    ),
    SeccionTextoYberia(
        "4. Ley N.° 29733 de Protección de Datos Personales",
        "La información sobre tu salud y los medicamentos que tomas es un dato sensible según la Ley N.° 29733 y " +
            "su reglamento. Por eso FarmaGuard la usa solo para lo que tú pides (analizar tu compra y avisarte de " +
            "tus tomas), no la transfiere a terceros y no la guarda en bancos de datos externos.\n\n" +
            "Tus derechos de acceso, rectificación, cancelación y oposición (ARCO) los ejerces directamente en la " +
            "app: puedes ver, corregir y borrar toda tu información en cualquier momento, sin pedir permiso a nadie."
    ),
    SeccionTextoYberia(
        "5. Cómo borrar tus datos",
        "• Desde la app: botón «i» de arriba → «Borrar todos mis datos».\n" +
            "• Desde Android: Ajustes → Aplicaciones → FarmaGuard → Almacenamiento → Borrar datos.\n" +
            "• Al desinstalar FarmaGuard también se borra todo lo que guardaste."
    ),
    SeccionTextoYberia(
        "6. Permisos que usa",
        "• Notificaciones: para avisarte a la hora de cada toma.\n" +
            "• Alarmas exactas: para que el aviso llegue a la hora justa.\n" +
            "• Iniciar al encender el celular: para volver a programar tus avisos después de reiniciarlo.\n" +
            "• Vibración: para que el aviso también vibre.\n\n" +
            "El botón de emergencia abre el teléfono con el 106 marcado: la llamada solo se hace si tú la confirmas."
    ),
    SeccionTextoYberia(
        "7. Sobre esta versión",
        "FarmaGuard es un proyecto académico del Grupo Yberia. Esta versión (1.1.0) se distribuye como archivo APK " +
            "y por ahora no está publicada en Google Play. Si cambian estos términos, la app te los mostrará otra vez."
    )
)

private data class PasoGuiaYberia(val tituloYberia: String, val textoYberia: String, val iconoYberia: @Composable () -> Unit)

private val PASOS_YBERIA = listOf(
    PasoGuiaYberia(
        "Bienvenido a FarmaGuard",
        "Te ayuda a comprar medicamentos de forma informada y a no olvidar tus tomas. Funciona sin internet.\n\n" +
            "Cambia de pantalla con la barra de abajo o deslizando el dedo a la izquierda o a la derecha.",
        { IconosYberia.Logo(64.dp) }
    ),
    PasoGuiaYberia(
        "1. Analizar",
        "Escribe lo que te ofrecen en la botica (marca, genérico u otro nombre) y agrégalo. También puedes pegar una receta completa.\n\n" +
            "Verde: sin problemas. Amarillo: consulta antes. Rojo: no deberían tomarse juntos o pagas dos veces por lo mismo.\n\n" +
            "Puedes compartir el resultado por WhatsApp.",
        { IconosYberia.Analizar(64.dp, LocalPaletaYberia.current.acento) }
    ),
    PasoGuiaYberia(
        "2. Mi botiquín",
        "Guarda los medicamentos que ya tomas a diario. FarmaGuard los compara automáticamente con lo que te ofrecen, " +
            "para avisarte si algo no combina con tu tratamiento.",
        { IconosYberia.Botiquin(64.dp) }
    ),
    PasoGuiaYberia(
        "3. Medicamentos",
        "Busca cualquier medicamento para ver para qué sirve, cómo se toma y con qué no combinarlo. " +
            "«Clorfeniramina», «maleato de clorfenamina» y «clorfenamina» muestran la misma ficha. " +
            "Las marcas con varios componentes, como Dr. Flu, muestran todos sus componentes.",
        { IconosYberia.Pildora(64.dp, LocalPaletaYberia.current.acento) }
    ),
    PasoGuiaYberia(
        "4. Recordatorios",
        "Toca «+ Nuevo recordatorio», elige el medicamento, si va antes, durante o después de comer y cada cuánto. " +
            "Te avisaremos con un sonido propio de FarmaGuard, aunque la app esté cerrada.\n\n" +
            "En el aviso toca «Ya la tomé» o «Posponer 10 min». En «Historial» verás las tomas cumplidas y olvidadas.",
        { IconosYberia.Reloj(64.dp) }
    ),
    PasoGuiaYberia(
        "5. Botones de arriba",
        "• Teléfono rojo: emergencias, abre el 106 (SAMU).\n" +
            "• i: aviso importante, términos, letra grande y alto contraste, y borrar tus datos.\n" +
            "• ?: esta guía.\n" +
            "• Luna o sol: tema oscuro o claro.\n\n" +
            "Recuerda: FarmaGuard no reemplaza a tu médico.",
        { IconosYberia.Info(64.dp, LocalPaletaYberia.current.acento) }
    )
)

@Composable
fun TerminosPantallaYberia(soloLectura: Boolean, alAceptar: () -> Unit, alCerrar: () -> Unit = {}) {
    val paleta = LocalPaletaYberia.current
    var leido by remember { mutableStateOf(soloLectura) }
    Box(Modifier.fillMaxSize().background(paleta.fondo).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Column(Modifier.widthIn(max = 680.dp).align(Alignment.CenterHorizontally)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconosYberia.Logo(40.dp)
                        Column(Modifier.padding(start = 12.dp)) {
                            TextoYberia("Términos y condiciones", EstilosYberia.h2)
                            TextoYberia("y política de privacidad", EstilosYberia.normal, paleta.textoSecundario)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    TarjetaAlertaYberia(
                        NivelRiesgoYberia.PRECAUCION,
                        "No reemplaza a tu médico",
                        "Usa FarmaGuard como guía. Ante cualquier duda consulta a un médico o químico farmacéutico. " +
                            "En una emergencia llama al 106 (SAMU).",
                        grande = false
                    )
                    TERMINOS_YBERIA.forEach { seccion ->
                        Spacer(Modifier.height(16.dp))
                        TextoYberia(seccion.tituloYberia, EstilosYberia.h3)
                        Spacer(Modifier.height(6.dp))
                        TextoYberia(seccion.textoYberia, EstilosYberia.normal)
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(paleta.superficie)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                if (soloLectura) {
                    BotonPrimarioYberia("Cerrar", alCerrar, Modifier.fillMaxWidth())
                } else {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Checkbox) { leido = !leido }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .background(if (leido) paleta.acento else paleta.superficie, CircleShape)
                                .border(2.dp, if (leido) paleta.acento else paleta.textoSecundario, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (leido) TextoYberia("✓", EstilosYberia.h4, Color.White)
                        }
                        TextoYberia(
                            "Leí y acepto los términos y la política de privacidad. Entiendo que FarmaGuard no reemplaza a un médico.",
                            EstilosYberia.normal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    BotonPrimarioYberia("Aceptar y continuar", alAceptar, Modifier.fillMaxWidth(), habilitado = leido)
                }
            }
        }
    }
}

@Composable
fun GuiaYberia(alTerminar: () -> Unit) {
    val paleta = LocalPaletaYberia.current
    val estado = rememberPagerState { PASOS_YBERIA.size }
    val alcance = rememberCoroutineScope()
    Dialog(onDismissRequest = alTerminar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        TarjetaYberia(Modifier.padding(16.dp).widthIn(max = 560.dp), relleno = 20.dp) {
            HorizontalPager(estado, Modifier.fillMaxWidth().height(360.dp)) { indice ->
                val paso = PASOS_YBERIA[indice]
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    paso.iconoYberia()
                    Spacer(Modifier.height(14.dp))
                    TextoYberia(paso.tituloYberia, EstilosYberia.h2)
                    Spacer(Modifier.height(10.dp))
                    TextoYberia(paso.textoYberia, EstilosYberia.normal)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(PASOS_YBERIA.size) { indice ->
                    Box(
                        Modifier
                            .padding(4.dp)
                            .size(if (indice == estado.currentPage) 10.dp else 8.dp)
                            .background(if (indice == estado.currentPage) paleta.acento else paleta.lineaSuave, CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            val ultimo = estado.currentPage == PASOS_YBERIA.lastIndex
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!ultimo) TextButton(onClick = alTerminar) { Text("Saltar guía") }
                Spacer(Modifier.weight(1f))
                BotonPrimarioYberia(if (ultimo) "Empezar" else "Siguiente", {
                    if (ultimo) alTerminar() else alcance.launch { estado.animateScrollToPage(estado.currentPage + 1) }
                })
            }
        }
    }
}

@Composable
fun InformacionYberia(
    accesible: Boolean,
    alCambiarAccesible: (Boolean) -> Unit,
    alVerTerminos: () -> Unit,
    alVerGuia: () -> Unit,
    alEmergencia: () -> Unit,
    alBorrarDatos: () -> Unit,
    alCerrar: () -> Unit
) {
    val paleta = LocalPaletaYberia.current
    var confirmarBorrado by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = alCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        TarjetaYberia(Modifier.padding(16.dp).widthIn(max = 560.dp), relleno = 20.dp) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconosYberia.Info(28.dp, paleta.acento)
                    TextoYberia("Aviso importante", EstilosYberia.h2, modifier = Modifier.padding(start = 10.dp).weight(1f))
                    BotonIconoYberia(alCerrar, "Cerrar") { IconosYberia.Cerrar(14.dp, paleta.textoSecundario) }
                }
                Spacer(Modifier.height(12.dp))
                TarjetaAlertaYberia(
                    NivelRiesgoYberia.PRECAUCION,
                    "No reemplaza a tu médico",
                    "FarmaGuard es una guía de compra informada. No diagnostica, no receta y no reemplaza la opinión de " +
                        "un médico certificado ni de un químico farmacéutico.",
                    grande = false
                )
                Spacer(Modifier.height(12.dp))
                TextoYberia(
                    "• La información es orientativa y pensada para adultos.\n" +
                        "• Las composiciones de las marcas son referenciales: verifica el empaque.\n" +
                        "• Que no aparezca una alerta no garantiza que la combinación sea segura.\n" +
                        "• Tus datos se guardan solo en este celular y no se envían a internet.",
                    EstilosYberia.normal
                )
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        TextoYberia("Letra grande y alto contraste", EstilosYberia.h4)
                        TextoYberia("Más fácil de leer para adultos mayores.", EstilosYberia.pequeno, paleta.textoSecundario)
                    }
                    InterruptorYberia(accesible, alCambiarAccesible)
                }
                Spacer(Modifier.height(16.dp))
                BotonSecundarioYberia("Términos y política de privacidad", alVerTerminos, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                BotonSecundarioYberia("Ver la guía de uso", alVerGuia, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                BotonEmergenciaYberia(alEmergencia, Modifier.fillMaxWidth())
                Spacer(Modifier.height(16.dp))
                BotonEnlaceYberia("Borrar todos mis datos", { confirmarBorrado = true }, icono = { IconosYberia.Eliminar(18.dp, paleta.acento) })
            }
        }
    }
    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("Borrar todos mis datos") },
            text = {
                Text(
                    "Se borrarán tus recordatorios, el historial de tomas, tu botiquín y tus preferencias. " +
                        "No se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarBorrado = false
                    alBorrarDatos()
                }) { Text("Borrar") }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun BotonEmergenciaYberia(alPulsar: () -> Unit, modifier: Modifier = Modifier) {
    val paleta = LocalPaletaYberia.current
    Row(
        modifier
            .background(paleta.emergencia, CircleShape)
            .clickable(role = Role.Button, onClick = alPulsar)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        IconosYberia.Telefono(18.dp, Color.White)
        Spacer(Modifier.size(8.dp))
        TextoYberia("Emergencia: llamar al 106 (SAMU)", EstilosYberia.h4, Color.White, lineas = 1)
    }
}

@Composable
fun ConfirmarEmergenciaYberia(alCerrar: () -> Unit) {
    val contexto = LocalContext.current
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Emergencia médica") },
        text = {
            Text(
                "Se abrirá el teléfono con el 106 (SAMU) ya marcado. Solo toca el botón de llamar.\n\n" +
                    "Llama si hay dificultad para respirar, dolor de pecho, desmayo, convulsiones, hinchazón de la cara " +
                    "o sospecha de intoxicación."
            )
        },
        confirmButton = {
            TextButton(onClick = {
                alCerrar()
                PermisosYberia.llamarEmergencia(contexto)
            }) { Text("Llamar al 106") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } }
    )
}
