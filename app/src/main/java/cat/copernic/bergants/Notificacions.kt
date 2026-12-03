package cat.copernic.bergants

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Centralitza les notificacions de l'app: crea el canal i mostra avisos
 * només si l'usuari ha donat permís (obligatori a partir d'Android 13).
 */
object Notificacions {

    const val CANAL_ID = "1"

    /** Crea el canal de notificacions (necessari a partir d'Android 8). */
    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ID,
                context.getString(R.string.app_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Avisos d'assajos, actuacions i notícies" }
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(canal)
        }
    }

    /** Indica si l'app pot mostrar notificacions. */
    fun tePermis(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    /** Mostra una notificació si l'usuari ho permet; si no, no fa res. */
    fun mostrar(context: Context, titol: String, contingut: String) {
        if (!tePermis(context)) return
        val notificacio = NotificationCompat.Builder(context, CANAL_ID)
            .setContentTitle(titol)
            .setContentText(contingut)
            .setSmallIcon(R.drawable.logo_bergants)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), notificacio)
        } catch (e: SecurityException) {
            // L'usuari ha retirat el permís just ara: no mostrem res.
        }
    }
}
