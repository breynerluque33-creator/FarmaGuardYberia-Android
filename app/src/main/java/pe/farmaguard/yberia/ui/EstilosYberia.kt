package pe.farmaguard.yberia.ui

import android.content.Context
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia

data class PaletaYberia(
    val oscuro: Boolean,
    val fondo: Color,
    val superficie: Color,
    val superficieSuave: Color,
    val lineaSuave: Color,
    val textoPrincipal: Color,
    val textoSecundario: Color,
    val acento: Color,
    val acentoSuave: Color,
    val interruptorApagado: Color,
    val altoContraste: Boolean = false
) {
    fun fondoNivel(nivel: NivelRiesgoYberia): Color = when (nivel) {
        NivelRiesgoYberia.SEGURO -> if (oscuro) Color(0xFF1F3A2C) else Color(0xFFEAF7EF)
        NivelRiesgoYberia.PRECAUCION -> if (oscuro) Color(0xFF3B3220) else Color(0xFFFFF7E1)
        NivelRiesgoYberia.PELIGRO -> if (oscuro) Color(0xFF432727) else Color(0xFFFDEDED)
    }

    fun colorNivel(nivel: NivelRiesgoYberia): Color = when (nivel) {
        NivelRiesgoYberia.SEGURO -> if (oscuro) Color(0xFF4CC38A) else Color(0xFF2F9E62)
        NivelRiesgoYberia.PRECAUCION -> if (oscuro) Color(0xFFF2C14E) else Color(0xFFE3A008)
        NivelRiesgoYberia.PELIGRO -> if (oscuro) Color(0xFFF07171) else Color(0xFFD64545)
    }

    fun textoNivel(nivel: NivelRiesgoYberia): Color = when (nivel) {
        NivelRiesgoYberia.SEGURO -> if (oscuro) Color(0xFFA7E8C6) else Color(0xFF1E6B42)
        NivelRiesgoYberia.PRECAUCION -> if (oscuro) Color(0xFFF7D98B) else Color(0xFF8A5A00)
        NivelRiesgoYberia.PELIGRO -> if (oscuro) Color(0xFFF8B4B4) else Color(0xFFA12C2C)
    }

    val emergencia: Color get() = if (oscuro) Color(0xFFF07171) else Color(0xFFC62828)
}

object EstilosYberia {

    const val AVISO_LEGAL = "FarmaGuard es una guía de compra informada. No diagnostica ni reemplaza " +
        "la consulta con un médico o químico farmacéutico."

    val ARCO = 6.dp
    val ARCO_TARJETA = 9.dp

    private const val PREFERENCIAS = "farmaguard_yberia"
    private const val CLAVE_TEMA_OSCURO = "temaOscuro"

    val claro = PaletaYberia(
        oscuro = false,
        fondo = Color(0xFFF6F7F9),
        superficie = Color(0xFFFFFFFF),
        superficieSuave = Color(0xFFF1F3F5),
        lineaSuave = Color(0xFFE3E6EA),
        textoPrincipal = Color(0xFF1F2933),
        textoSecundario = Color(0xFF6B7280),
        acento = Color(0xFF0F766E),
        acentoSuave = Color(0xFFE3F3F1),
        interruptorApagado = Color(0xFFCBD0D6)
    )

    val oscuro = PaletaYberia(
        oscuro = true,
        fondo = Color(0xFF1E1F22),
        superficie = Color(0xFF2A2C30),
        superficieSuave = Color(0xFF34373C),
        lineaSuave = Color(0xFF43464C),
        textoPrincipal = Color(0xFFE6E8EB),
        textoSecundario = Color(0xFF9CA3AF),
        acento = Color(0xFF2BB3A3),
        acentoSuave = Color(0xFF1E3B39),
        interruptorApagado = Color(0xFF5A5E66)
    )

    val claroAltoContraste = PaletaYberia(
        oscuro = false,
        fondo = Color(0xFFFFFFFF),
        superficie = Color(0xFFFFFFFF),
        superficieSuave = Color(0xFFEDEDED),
        lineaSuave = Color(0xFF4A4A4A),
        textoPrincipal = Color(0xFF000000),
        textoSecundario = Color(0xFF262626),
        acento = Color(0xFF00524A),
        acentoSuave = Color(0xFFD2ECE8),
        interruptorApagado = Color(0xFF6B6B6B),
        altoContraste = true
    )

    val oscuroAltoContraste = PaletaYberia(
        oscuro = true,
        fondo = Color(0xFF000000),
        superficie = Color(0xFF111111),
        superficieSuave = Color(0xFF262626),
        lineaSuave = Color(0xFFC8C8C8),
        textoPrincipal = Color(0xFFFFFFFF),
        textoSecundario = Color(0xFFE6E6E6),
        acento = Color(0xFF5EEAD4),
        acentoSuave = Color(0xFF0B3B36),
        interruptorApagado = Color(0xFF9A9A9A),
        altoContraste = true
    )

    const val ESCALA_LETRA_GRANDE_YBERIA = 1.3f

    fun paleta(oscuro: Boolean, accesible: Boolean): PaletaYberia = when {
        accesible && oscuro -> oscuroAltoContraste
        accesible -> claroAltoContraste
        oscuro -> this.oscuro
        else -> claro
    }

    val h1 = TextStyle(fontSize = 25.sp, fontWeight = FontWeight.Bold, lineHeight = 31.sp)
    val h2 = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold, lineHeight = 27.sp)
    val h3 = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp)
    val h4 = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
    val normal = TextStyle(fontSize = 15.sp, lineHeight = 21.sp)
    val pequeno = TextStyle(fontSize = 13.sp, lineHeight = 17.sp)

    fun temaGuardado(contexto: Context): Boolean? {
        val preferencias = contexto.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
        return if (preferencias.contains(CLAVE_TEMA_OSCURO)) preferencias.getBoolean(CLAVE_TEMA_OSCURO, false) else null
    }

    fun guardarTema(contexto: Context, oscuro: Boolean) {
        contexto.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE).edit()
            .putBoolean(CLAVE_TEMA_OSCURO, oscuro).apply()
    }
}

val LocalPaletaYberia = staticCompositionLocalOf { EstilosYberia.claro }

@Composable
fun TemaYberia(oscuro: Boolean, accesible: Boolean = false, contenido: @Composable () -> Unit) {
    val paleta = EstilosYberia.paleta(oscuro, accesible)
    val densidad = LocalDensity.current
    val escala = if (accesible) EstilosYberia.ESCALA_LETRA_GRANDE_YBERIA else 1f
    val esquema = if (oscuro) {
        darkColorScheme(
            primary = paleta.acento,
            onPrimary = Color.White,
            background = paleta.fondo,
            surface = paleta.superficie,
            onSurface = paleta.textoPrincipal,
            onBackground = paleta.textoPrincipal,
            surfaceContainerHigh = paleta.superficie,
            surfaceContainerHighest = paleta.superficieSuave,
            outline = paleta.lineaSuave
        )
    } else {
        lightColorScheme(
            primary = paleta.acento,
            onPrimary = Color.White,
            background = paleta.fondo,
            surface = paleta.superficie,
            onSurface = paleta.textoPrincipal,
            onBackground = paleta.textoPrincipal,
            surfaceContainerHigh = paleta.superficie,
            surfaceContainerHighest = paleta.superficieSuave,
            outline = paleta.lineaSuave
        )
    }
    val seleccion = TextSelectionColors(handleColor = paleta.acento, backgroundColor = paleta.acento.copy(alpha = 0.3f))
    MaterialTheme(colorScheme = esquema) {
        CompositionLocalProvider(
            LocalPaletaYberia provides paleta,
            LocalTextSelectionColors provides seleccion,
            LocalDensity provides Density(densidad.density, densidad.fontScale * escala)
        ) {
            contenido()
        }
    }
}
