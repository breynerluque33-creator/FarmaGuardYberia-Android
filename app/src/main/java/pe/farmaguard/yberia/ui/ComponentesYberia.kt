package pe.farmaguard.yberia.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia
import pe.farmaguard.yberia.servicio.MedicamentoYberiaService
import pe.farmaguard.yberia.util.SinonimosYberia
import pe.farmaguard.yberia.util.TextoYberia

@Composable
fun TarjetaYberia(
    modifier: Modifier = Modifier,
    fondo: Color = LocalPaletaYberia.current.superficie,
    conBorde: Boolean = true,
    relleno: Dp = 18.dp,
    atenuada: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val paleta = LocalPaletaYberia.current
    val forma = RoundedCornerShape(EstilosYberia.ARCO_TARJETA)
    var base = modifier.fillMaxWidth()
    if (!paleta.oscuro) {
        base = base.shadow(2.dp, forma, ambientColor = Color(0x220F172A), spotColor = Color(0x220F172A))
    }
    base = base.clip(forma).background(fondo, forma)
    if (conBorde) base = base.border(1.dp, paleta.lineaSuave, forma)
    Column(
        base.padding(relleno).alpha(if (atenuada) 0.55f else 1f),
        content = contenido
    )
}

@Composable
fun TextoYberia(
    texto: String,
    estilo: TextStyle = EstilosYberia.normal,
    color: Color = LocalPaletaYberia.current.textoPrincipal,
    modifier: Modifier = Modifier,
    lineas: Int = Int.MAX_VALUE,
    alineacion: TextAlign? = null
) {
    Text(
        texto,
        modifier = modifier,
        style = estilo.copy(color = color),
        maxLines = lineas,
        overflow = if (lineas == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
        textAlign = alineacion
    )
}

@Composable
fun TarjetaAlertaYberia(
    nivel: NivelRiesgoYberia,
    titulo: String,
    detalle: String,
    grande: Boolean,
    modifier: Modifier = Modifier,
    pie: (@Composable () -> Unit)? = null
) {
    val paleta = LocalPaletaYberia.current
    TarjetaYberia(
        modifier = modifier,
        fondo = paleta.fondoNivel(nivel),
        conBorde = false,
        relleno = if (grande) 20.dp else 16.dp
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(if (grande) 16.dp else 14.dp)) {
            IconosYberia.Nivel(nivel, if (grande) 40.dp else 26.dp)
            Column(Modifier.weight(1f)) {
                TextoYberia(
                    titulo,
                    if (grande) EstilosYberia.h2 else EstilosYberia.h4.copy(fontWeight = FontWeight.Bold),
                    paleta.textoNivel(nivel)
                )
                Spacer(Modifier.height(if (grande) 6.dp else 4.dp))
                TextoYberia(detalle, EstilosYberia.normal, paleta.textoPrincipal)
                if (pie != null) {
                    Spacer(Modifier.height(10.dp))
                    pie()
                }
            }
        }
    }
}

@Composable
fun InsigniaYberia(
    texto: String,
    fondo: Color,
    color: Color,
    icono: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier
            .background(fondo, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        icono?.invoke()
        TextoYberia(texto, EstilosYberia.pequeno, color)
    }
}

@Composable
fun BotonPrimarioYberia(
    texto: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    conMas: Boolean = false,
    habilitado: Boolean = true
) {
    val paleta = LocalPaletaYberia.current
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val relleno = when {
        !habilitado -> paleta.textoSecundario
        presionado -> lerp(paleta.acento, Color.Black, 0.25f)
        else -> paleta.acento
    }
    Row(
        modifier
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(EstilosYberia.ARCO))
            .background(relleno)
            .clickable(interaccion, null, enabled = habilitado, role = Role.Button, onClick = alPulsar)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (conMas) {
            IconosYberia.Mas(14.dp, Color.White)
            Spacer(Modifier.width(8.dp))
        }
        TextoYberia(
            texto,
            EstilosYberia.normal.copy(fontWeight = FontWeight.Bold),
            Color.White,
            lineas = 1
        )
    }
}

@Composable
fun BotonSecundarioYberia(
    texto: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    pequeno: Boolean = false
) {
    val paleta = LocalPaletaYberia.current
    Box(
        modifier
            .heightIn(min = if (pequeno) 34.dp else 44.dp)
            .clip(RoundedCornerShape(EstilosYberia.ARCO))
            .background(paleta.superficie)
            .border(BorderStroke(1.dp, paleta.lineaSuave), RoundedCornerShape(EstilosYberia.ARCO))
            .clickable(role = Role.Button, onClick = alPulsar)
            .padding(horizontal = if (pequeno) 12.dp else 16.dp, vertical = if (pequeno) 6.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        TextoYberia(texto, if (pequeno) EstilosYberia.pequeno else EstilosYberia.normal, paleta.textoPrincipal, lineas = 1)
    }
}

@Composable
fun BotonEnlaceYberia(
    texto: String,
    alPulsar: () -> Unit,
    icono: @Composable () -> Unit
) {
    val paleta = LocalPaletaYberia.current
    Row(
        Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(EstilosYberia.ARCO))
            .clickable(role = Role.Button, onClick = alPulsar)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icono()
        TextoYberia(texto, EstilosYberia.normal, paleta.acento)
    }
}

@Composable
fun BotonIconoYberia(
    alPulsar: () -> Unit,
    descripcion: String,
    habilitado: Boolean = true,
    icono: @Composable () -> Unit
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(enabled = habilitado, role = Role.Button, onClickLabel = descripcion, onClick = alPulsar)
            .alpha(if (habilitado) 1f else 0.35f),
        contentAlignment = Alignment.Center
    ) {
        icono()
    }
}

@Composable
fun <T> SegmentadoYberia(
    valores: List<T>,
    seleccion: T?,
    texto: (T) -> String,
    alCambiar: (T) -> Unit,
    modifier: Modifier = Modifier,
    relleno: PaddingValues = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
) {
    val paleta = LocalPaletaYberia.current
    Row(
        modifier
            .background(paleta.superficieSuave, CircleShape)
            .border(1.dp, paleta.lineaSuave, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        valores.forEach { valor ->
            val elegido = valor == seleccion
            Box(
                Modifier
                    .weight(texto(valor).length.coerceAtLeast(4).toFloat())
                    .clip(CircleShape)
                    .background(if (elegido) paleta.acento else Color.Transparent)
                    .clickable(role = Role.Tab) { alCambiar(valor) }
                    .padding(relleno),
                contentAlignment = Alignment.Center
            ) {
                TextoYberia(
                    texto(valor),
                    EstilosYberia.pequeno.copy(fontWeight = if (elegido) FontWeight.SemiBold else null),
                    if (elegido) Color.White else paleta.textoSecundario,
                    lineas = 1,
                    alineacion = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun InterruptorYberia(encendido: Boolean, alCambiar: (Boolean) -> Unit) {
    val paleta = LocalPaletaYberia.current
    Box(
        Modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(CircleShape)
            .background(if (encendido) paleta.acento else paleta.interruptorApagado)
            .clickable(role = Role.Switch) { alCambiar(!encendido) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .offset(x = if (encendido) 23.dp else 3.dp)
                .size(20.dp)
                .shadow(1.dp, CircleShape)
                .background(Color.White, CircleShape)
        )
    }
}

@Composable
fun CampoTextoYberia(
    valor: String,
    alCambiar: (String) -> Unit,
    ayuda: String,
    modifier: Modifier = Modifier,
    unaLinea: Boolean = true,
    lineasMinimas: Int = 1,
    accionTeclado: ImeAction = ImeAction.Done,
    alConfirmar: () -> Unit = {},
    iconoInicial: (@Composable () -> Unit)? = null,
    conBorrar: Boolean = false
) {
    val paleta = LocalPaletaYberia.current
    BasicTextField(
        value = valor,
        onValueChange = alCambiar,
        singleLine = unaLinea,
        minLines = lineasMinimas,
        textStyle = EstilosYberia.normal.copy(color = paleta.textoPrincipal),
        cursorBrush = SolidColor(paleta.acento),
        keyboardOptions = KeyboardOptions(imeAction = accionTeclado),
        keyboardActions = KeyboardActions(onAny = { alConfirmar() }),
        modifier = modifier,
        decorationBox = { campo ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
                    .background(paleta.superficie, RoundedCornerShape(EstilosYberia.ARCO))
                    .border(1.dp, paleta.lineaSuave, RoundedCornerShape(EstilosYberia.ARCO))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = if (unaLinea) Alignment.CenterVertically else Alignment.Top
            ) {
                if (iconoInicial != null) {
                    iconoInicial()
                    Spacer(Modifier.width(10.dp))
                }
                Box(Modifier.weight(1f)) {
                    if (valor.isEmpty()) {
                        TextoYberia(ayuda, EstilosYberia.normal, paleta.textoSecundario, lineas = if (unaLinea) 1 else Int.MAX_VALUE)
                    }
                    campo()
                }
                if (conBorrar && valor.isNotEmpty()) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(paleta.superficieSuave)
                            .clickable(onClickLabel = "Borrar") { alCambiar("") },
                        contentAlignment = Alignment.Center
                    ) {
                        IconosYberia.Cerrar(10.dp, paleta.textoSecundario)
                    }
                }
            }
        }
    )
}

@Composable
fun CampoBusquedaYberia(
    texto: String,
    alCambiar: (String) -> Unit,
    catalogo: List<MedicamentoYberia>,
    ayuda: String,
    alElegir: (MedicamentoYberia) -> Unit,
    modifier: Modifier = Modifier,
    alConfirmar: () -> Unit = {},
    mostrarSugerencias: Boolean = true
) {
    val paleta = LocalPaletaYberia.current
    val consulta = TextoYberia.normalizar(texto)
    val sugerencias = remember(consulta, catalogo) {
        val terminos = SinonimosYberia.terminosDeBusqueda(consulta)
        if (terminos.isEmpty()) {
            emptyList()
        } else {
            catalogo
                .filter {
                    SinonimosYberia.coincide(it.nombre, terminos) || SinonimosYberia.coincide(it.principioActivo, terminos)
                }
                .sortedWith(
                    compareBy<MedicamentoYberia> { MedicamentoYberiaService.prioridad(it, terminos) }.thenBy { it.nombre }
                )
                .take(6)
        }
    }
    Column(modifier) {
        CampoTextoYberia(
            valor = texto,
            alCambiar = alCambiar,
            ayuda = ayuda,
            modifier = Modifier.fillMaxWidth(),
            accionTeclado = ImeAction.Search,
            alConfirmar = alConfirmar,
            iconoInicial = { IconosYberia.Buscar(18.dp) },
            conBorrar = true
        )
        val exacta = sugerencias.size == 1 && TextoYberia.iguales(sugerencias[0].nombre, texto)
        if (mostrarSugerencias && sugerencias.isNotEmpty() && !exacta) {
            Spacer(Modifier.height(4.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(EstilosYberia.ARCO))
                    .background(paleta.superficie, RoundedCornerShape(EstilosYberia.ARCO))
                    .border(1.dp, paleta.lineaSuave, RoundedCornerShape(EstilosYberia.ARCO))
                    .padding(4.dp)
            ) {
                sugerencias.forEach { m ->
                    FilaMedicamentoYberia(m, seleccionado = false, alPulsar = { alElegir(m) })
                }
            }
        }
    }
}

@Composable
fun FilaMedicamentoYberia(m: MedicamentoYberia, seleccionado: Boolean, alPulsar: () -> Unit) {
    val paleta = LocalPaletaYberia.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(EstilosYberia.ARCO))
            .background(if (seleccionado) paleta.acento else Color.Transparent)
            .clickable(onClick = alPulsar)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        TextoYberia(m.nombre, EstilosYberia.h4, if (seleccionado) Color.White else paleta.textoPrincipal, lineas = 1)
        Spacer(Modifier.height(1.dp))
        TextoYberia(
            m.principioActivo + " · " + m.concentracion,
            EstilosYberia.pequeno,
            if (seleccionado) Color.White.copy(alpha = 0.82f) else paleta.textoSecundario,
            lineas = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FichaMedicamentoYberia(m: MedicamentoYberia, grande: Boolean, pie: (@Composable () -> Unit)? = null) {
    val paleta = LocalPaletaYberia.current
    TarjetaYberia(relleno = if (grande) 22.dp else 18.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!grande) IconosYberia.Avatar(m.nombre, 38.dp)
            Column(Modifier.weight(1f)) {
                TextoYberia(m.nombre, if (grande) EstilosYberia.h1 else EstilosYberia.h3)
                Spacer(Modifier.height(2.dp))
                TextoYberia(m.principioActivo + " · " + m.concentracion, EstilosYberia.normal, paleta.textoSecundario)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InsigniaYberia(m.categoria, paleta.acentoSuave, paleta.acento)
                    InsigniaYberia(
                        m.momentoComida.etiqueta, paleta.superficieSuave, paleta.textoPrincipal,
                        icono = { IconosYberia.Reloj(12.dp) }
                    )
                    if (m.requiereReceta) {
                        InsigniaYberia(
                            "Requiere receta",
                            paleta.fondoNivel(NivelRiesgoYberia.PELIGRO),
                            paleta.textoNivel(NivelRiesgoYberia.PELIGRO)
                        )
                    }
                }
                BloqueFichaYberia("¿Para qué sirve?", m.descripcion)
                BloqueFichaYberia("Cómo se toma", m.dosisSugerida)
                BloqueFichaYberia("Consejos", m.consejos)
                if (grande) {
                    BloqueFichaYberia("También se conoce como", nombresAlternativos(m, SinonimosYberia::otrosNombres))
                    BloqueFichaYberia("Otras marcas con el mismo componente", nombresAlternativos(m, SinonimosYberia::marcas))
                }
                if (pie != null) {
                    Spacer(Modifier.height(14.dp))
                    pie()
                }
            }
        }
    }
}

private fun nombresAlternativos(m: MedicamentoYberia, fuente: (String) -> List<String>): String {
    val compuesto = m.principios.size > 1
    return m.principios
        .filter { fuente(it).isNotEmpty() }
        .joinToString(if (compuesto) "\n" else "") { (if (compuesto) "$it: " else "") + fuente(it).joinToString(", ") }
}

@Composable
private fun BloqueFichaYberia(titulo: String, contenido: String?) {
    if (contenido.isNullOrBlank()) return
    Spacer(Modifier.height(14.dp))
    TextoYberia(titulo, EstilosYberia.h4)
    Spacer(Modifier.height(3.dp))
    TextoYberia(contenido, EstilosYberia.normal)
}

@Composable
fun BarrasDialogoYberia() {
    val vista = LocalView.current
    val oscuro = LocalPaletaYberia.current.oscuro
    SideEffect {
        (vista.parent as? DialogWindowProvider)?.window?.let { ventana ->
            WindowCompat.getInsetsController(ventana, ventana.decorView).apply {
                isAppearanceLightStatusBars = !oscuro
                isAppearanceLightNavigationBars = !oscuro
            }
        }
    }
}

@Composable
fun SeccionYberia(titulo: String) {
    TextoYberia(
        titulo,
        EstilosYberia.h4,
        LocalPaletaYberia.current.textoSecundario,
        Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 4.dp)
    )
}

@Composable
fun EncabezadoYberia(titulo: String, subtitulo: String) {
    Column(Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
        TextoYberia(titulo, EstilosYberia.h2)
        Spacer(Modifier.height(2.dp))
        TextoYberia(subtitulo, EstilosYberia.normal, LocalPaletaYberia.current.textoSecundario)
    }
}

@Composable
fun FilaIconoYberia(icono: @Composable () -> Unit, contenido: @Composable RowScope.() -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        icono()
        contenido()
    }
}
