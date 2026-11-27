package pe.farmaguard.yberia

import android.app.Application
import android.content.Context
import pe.farmaguard.yberia.alarmas.AlarmasYberia
import pe.farmaguard.yberia.datos.BaseDatosYberia
import pe.farmaguard.yberia.servicio.BotiquinYberiaService
import pe.farmaguard.yberia.servicio.CompatibilidadYberiaService
import pe.farmaguard.yberia.servicio.MedicamentoYberiaService
import pe.farmaguard.yberia.servicio.RecordatorioYberiaService

class AplicacionYberia : Application() {

    val baseDatosYberia by lazy { BaseDatosYberia(this) }
    val medicamentoYberiaService by lazy { MedicamentoYberiaService(baseDatosYberia) }
    val compatibilidadYberiaService by lazy { CompatibilidadYberiaService(baseDatosYberia) }
    val botiquinYberiaService by lazy { BotiquinYberiaService(baseDatosYberia, medicamentoYberiaService) }
    val recordatorioYberiaService by lazy {
        RecordatorioYberiaService(baseDatosYberia).also { servicio ->
            servicio.alCambiar { AlarmasYberia.programar(this) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        AlarmasYberia.crearCanal(this)
        Thread {
            medicamentoYberiaService.listarTodos()
            compatibilidadYberiaService.interaccionesConocidas(medicamentoYberiaService.listarTodos().first())
            AlarmasYberia.programar(this)
        }.start()
    }

    companion object {
        fun de(contexto: Context): AplicacionYberia = contexto.applicationContext as AplicacionYberia
    }
}
