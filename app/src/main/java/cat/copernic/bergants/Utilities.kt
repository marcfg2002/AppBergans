package cat.copernic.bergants

import android.view.View
import android.widget.ProgressBar
import androidx.annotation.Keep
import androidx.appcompat.app.AlertDialog
import com.google.android.material.snackbar.Snackbar
import android.util.Patterns

@Keep
class Utilities {
    fun campEsBuit(correu: String, contrasenya: String): Boolean {
        return correu.isNotEmpty() && contrasenya.isNotEmpty()
    }

    fun View.snack(message: String) {
        Snackbar.make(this, message, Snackbar.LENGTH_LONG).show()
    }

    // Validació estàndard d'Android: accepta majúscules, guions i dominis llargs (.com, .barcelona...)
    fun isValidEmail(email: CharSequence?): Boolean {
        return !email.isNullOrBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    //Funcions de la barra de progrés
    private var progressBar: ProgressBar? = null

    fun setProgressBar(bar: ProgressBar) {
        progressBar = bar
    }

    fun showProgressBar() {
        progressBar!!.visibility = View.VISIBLE
    }

    fun hideProgressBar() {
        progressBar!!.visibility = View.INVISIBLE
    }
}