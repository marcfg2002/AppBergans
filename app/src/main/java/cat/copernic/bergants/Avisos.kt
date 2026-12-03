package cat.copernic.bergants

import android.content.Context
import androidx.core.content.edit
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/**
 * Preferències d'avisos (pantalla Configuració) i detecció de novetats.
 *
 * Mentre l'app està oberta, escolta les col·leccions d'assajos, actuacions i notícies
 * i mostra una notificació quan n'apareix una de nova, si l'usuari té aquell avís activat.
 */
object Avisos {

    enum class Tipus(val clau: String, val coleccio: String, val campTitol: String, val titolAvis: Int) {
        ASSAJOS("assajos", "Assajos", "titolAssaig", R.string.nou_assaig),
        ACTUACIONS("actuacions", "Actuacions", "titolActuacio", R.string.nova_actuacio),
        NOVETATS("novetats", "Noticies", "titolNoticia", R.string.nova_noticia)
    }

    private const val PREFS = "avisos"
    private val registres = mutableListOf<ListenerRegistration>()

    fun activat(context: Context, tipus: Tipus): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(tipus.clau, true)

    fun guardar(context: Context, tipus: Tipus, actiu: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(tipus.clau, actiu) }
    }

    /** Comença a escoltar novetats. Es crida des de l'activitat principal. */
    fun escoltar(context: Context) {
        aturar()
        val app = context.applicationContext
        val bd = FirebaseFirestore.getInstance()
        Tipus.entries.forEach { tipus ->
            var primeraLectura = true
            registres += bd.collection(tipus.coleccio).addSnapshotListener { snapshot, _ ->
                if (snapshot == null) return@addSnapshotListener
                // La primera lectura és el contingut que ja existia: no és cap novetat
                if (primeraLectura) {
                    primeraLectura = false
                    return@addSnapshotListener
                }
                snapshot.documentChanges
                    .filter { it.type == DocumentChange.Type.ADDED && !it.document.metadata.hasPendingWrites() }
                    .forEach { canvi ->
                        if (activat(app, tipus)) {
                            val titol = canvi.document.getString(tipus.campTitol) ?: canvi.document.id
                            Notificacions.mostrar(app, app.getString(tipus.titolAvis), titol)
                        }
                    }
            }
        }
    }

    fun aturar() {
        registres.forEach { it.remove() }
        registres.clear()
    }
}
