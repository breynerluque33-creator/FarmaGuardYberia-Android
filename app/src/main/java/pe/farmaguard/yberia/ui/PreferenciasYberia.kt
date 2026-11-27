package pe.farmaguard.yberia.ui

import android.content.Context

object PreferenciasYberia {

    private const val ARCHIVO_YBERIA = "farmaguard_yberia"
    private const val CLAVE_TERMINOS_YBERIA = "terminosAceptados"
    private const val CLAVE_GUIA_YBERIA = "guiaVista"
    private const val CLAVE_ACCESIBLE_YBERIA = "letraGrandeAltoContraste"
    private const val CLAVE_COMPARAR_BOTIQUIN_YBERIA = "compararBotiquin"
    const val VERSION_TERMINOS_YBERIA = 1

    private fun preferencias(contexto: Context) = contexto.getSharedPreferences(ARCHIVO_YBERIA, Context.MODE_PRIVATE)

    fun terminosAceptados(contexto: Context): Boolean =
        preferencias(contexto).getInt(CLAVE_TERMINOS_YBERIA, 0) >= VERSION_TERMINOS_YBERIA

    fun aceptarTerminos(contexto: Context) {
        preferencias(contexto).edit().putInt(CLAVE_TERMINOS_YBERIA, VERSION_TERMINOS_YBERIA).apply()
    }

    fun guiaVista(contexto: Context): Boolean = preferencias(contexto).getBoolean(CLAVE_GUIA_YBERIA, false)

    fun marcarGuiaVista(contexto: Context) {
        preferencias(contexto).edit().putBoolean(CLAVE_GUIA_YBERIA, true).apply()
    }

    fun accesible(contexto: Context): Boolean = preferencias(contexto).getBoolean(CLAVE_ACCESIBLE_YBERIA, false)

    fun guardarAccesible(contexto: Context, activo: Boolean) {
        preferencias(contexto).edit().putBoolean(CLAVE_ACCESIBLE_YBERIA, activo).apply()
    }

    fun compararBotiquin(contexto: Context): Boolean =
        preferencias(contexto).getBoolean(CLAVE_COMPARAR_BOTIQUIN_YBERIA, true)

    fun guardarCompararBotiquin(contexto: Context, activo: Boolean) {
        preferencias(contexto).edit().putBoolean(CLAVE_COMPARAR_BOTIQUIN_YBERIA, activo).apply()
    }

    fun borrarTodo(contexto: Context) {
        preferencias(contexto).edit().clear().apply()
        contexto.getSharedPreferences("alarmas_yberia", Context.MODE_PRIVATE).edit().clear().apply()
    }
}
