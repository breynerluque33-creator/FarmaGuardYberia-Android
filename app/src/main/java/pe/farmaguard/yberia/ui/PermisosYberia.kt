package pe.farmaguard.yberia.ui

import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

object PermisosYberia {

    fun notificacionesActivas(contexto: Context): Boolean = NotificationManagerCompat.from(contexto).areNotificationsEnabled()

    fun alarmasExactasPermitidas(contexto: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            contexto.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun abrirAjustesNotificaciones(contexto: Context) {
        abrir(
            contexto,
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName)
        )
    }

    fun abrirAjustesAlarmasExactas(contexto: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            abrir(
                contexto,
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + contexto.packageName))
            )
        }
    }

    fun llamarEmergencia(contexto: Context) {
        abrir(contexto, Intent(Intent.ACTION_DIAL, Uri.parse("tel:106")))
    }

    private fun abrir(contexto: Context, intencion: Intent) {
        try {
            contexto.startActivity(intencion.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            contexto.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + contexto.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
