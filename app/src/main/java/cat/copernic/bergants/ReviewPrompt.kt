package cat.copernic.bergants

import android.app.Activity
import android.content.Context
import androidx.core.content.edit
import com.google.android.play.core.review.ReviewManagerFactory
import java.util.concurrent.TimeUnit

/**
 * Demana a l'usuari que valori l'app amb l'API oficial de Google Play (In-App Review).
 *
 * Substitueix la llibreria android-rate, que ja no es pot descarregar (JCenter va tancar).
 * Manté el mateix comportament: es mostra a partir de la segona vegada que s'obre l'app
 * i, com a màxim, un cop al dia. Google Play decideix si finalment mostra el diàleg.
 */
object ReviewPrompt {

    private const val PREFS = "review_prompt"
    private const val KEY_LAUNCHES = "launches"
    private const val KEY_LAST_REQUEST = "last_request"
    private const val MIN_LAUNCHES = 2
    private val MIN_INTERVAL_MS = TimeUnit.DAYS.toMillis(1)

    /** Compta una obertura de la pantalla principal i, si toca, demana la valoració. */
    fun onLaunch(activity: Activity) {
        val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val launches = prefs.getInt(KEY_LAUNCHES, 0) + 1
        prefs.edit { putInt(KEY_LAUNCHES, launches) }

        val now = System.currentTimeMillis()
        val lastRequest = prefs.getLong(KEY_LAST_REQUEST, 0L)
        if (launches < MIN_LAUNCHES || now - lastRequest < MIN_INTERVAL_MS) return

        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { request ->
            if (request.isSuccessful && !activity.isFinishing) {
                prefs.edit { putLong(KEY_LAST_REQUEST, now) }
                manager.launchReviewFlow(activity, request.result)
            }
        }
    }
}
