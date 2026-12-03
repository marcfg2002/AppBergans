package cat.copernic.bergants

import android.view.View
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import coil.load
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

/**
 * Lògica comuna de les pantalles "Afegir cotxe" i "Editar cotxe", que comparteixen
 * el mateix formulari: punt de sortida, hora i places d'anada, i tornada opcional.
 */
class FormulariCotxe(private val arrel: View) {

    companion object {
        /** De 1 a 8 places per trajecte. */
        val PLACES = (1..8).map { it.toString() }

        /** Hores de 06:00 a 23:30, cada mitja hora. */
        val HORES = (6..23).flatMap { h -> listOf("%02d:00".format(h), "%02d:30".format(h)) }

        /** Carrega el nom i la foto del membre al capçal del formulari. */
        fun carregarMembre(correu: String, nom: TextView, foto: ImageView) {
            FirebaseFirestore.getInstance().collection("Membres").document(correu).get()
                .addOnSuccessListener { doc -> nom.text = doc.getString("nomMembre") ?: correu }
            FirebaseStorage.getInstance().reference.child("imatge/membre/$correu").downloadUrl
                .addOnSuccessListener { url -> foto.load(url) }
        }
    }

    private val ubicacio = arrel.findViewById<TextInputEditText>(R.id.ubicacioCotxeAnada)
    private val placesAnada = arrel.findViewById<Spinner>(R.id.spinnerPlacesAnada)
    private val horaAnada = arrel.findViewById<Spinner>(R.id.spinnerHoraAnada)
    private val placesTornada = arrel.findViewById<Spinner>(R.id.spinnerPlacesTornada)
    private val horaTornada = arrel.findViewById<Spinner>(R.id.spinnerHoraTornada)
    private val teTornada = arrel.findViewById<Switch>(R.id.adminMembre)

    init {
        omplir(placesAnada, PLACES)
        omplir(placesTornada, PLACES)
        omplir(horaAnada, HORES)
        omplir(horaTornada, HORES)
        placesAnada.setSelection(3)          // 4 places per defecte
        placesTornada.setSelection(3)
        horaAnada.setSelection(HORES.indexOf("09:00"))
        horaTornada.setSelection(HORES.indexOf("19:00"))
        teTornada.isChecked = true
        teTornada.setOnCheckedChangeListener { _, actiu -> activarTornada(actiu) }
    }

    private fun omplir(spinner: Spinner, valors: List<String>) {
        spinner.adapter = ArrayAdapter(arrel.context, android.R.layout.simple_spinner_dropdown_item, valors)
    }

    private fun activarTornada(actiu: Boolean) {
        placesTornada.isEnabled = actiu
        horaTornada.isEnabled = actiu
        placesTornada.alpha = if (actiu) 1f else 0.4f
        horaTornada.alpha = if (actiu) 1f else 0.4f
    }

    /** Omple el formulari amb un cotxe ja guardat. */
    fun carregar(cotxe: DocumentSnapshot) {
        ubicacio.setText(cotxe.getString("ubicacio"))
        seleccionar(placesAnada, PLACES, Transport.enter(cotxe, "placesAnada").toString())
        seleccionar(horaAnada, HORES, cotxe.getString("horaAnada"))
        val tornada = cotxe.getBoolean("teTornada") == true
        teTornada.isChecked = tornada
        activarTornada(tornada)
        if (tornada) {
            seleccionar(placesTornada, PLACES, Transport.enter(cotxe, "placesTornada").toString())
            seleccionar(horaTornada, HORES, cotxe.getString("horaTornada"))
        }
    }

    private fun seleccionar(spinner: Spinner, valors: List<String>, valor: String?) {
        val i = valors.indexOf(valor)
        if (i >= 0) spinner.setSelection(i)
    }

    /** Retorna les dades del formulari, o null si falta el punt de sortida. */
    fun llegir(): Map<String, Any>? {
        val sortida = ubicacio.text?.toString()?.trim().orEmpty()
        if (sortida.isEmpty()) {
            ubicacio.error = arrel.context.getString(R.string.cotxe_falta_ubicacio)
            return null
        }
        val tornada = teTornada.isChecked
        return mapOf(
            "ubicacio" to sortida,
            "placesAnada" to placesAnada.selectedItem.toString().toInt(),
            "horaAnada" to horaAnada.selectedItem.toString(),
            "teTornada" to tornada,
            "placesTornada" to if (tornada) placesTornada.selectedItem.toString().toInt() else 0,
            "horaTornada" to if (tornada) horaTornada.selectedItem.toString() else ""
        )
    }
}
