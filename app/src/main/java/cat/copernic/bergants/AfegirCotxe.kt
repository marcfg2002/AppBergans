package cat.copernic.bergants

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.Keep
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.firebase.firestore.FieldValue

/**
 * Permet a un membre oferir el seu cotxe per anar a una actuació.
 * El cotxe es guarda a `Actuacions/{títol}/Cotxes/{correu}`.
 */
@Keep
class AfegirCotxe : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? =
        inflater.inflate(R.layout.fragment_afegir_cotxe, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val titol = arguments?.getString(Transport.ARG_TITOL)
        val correu = Transport.correuActual()
        if (titol.isNullOrBlank() || correu == null) {
            findNavController().popBackStack()
            return
        }

        FormulariCotxe.carregarMembre(correu, view.findViewById<TextView>(R.id.nomUsuari), view.findViewById<ImageView>(R.id.imgMembre))
        val formulari = FormulariCotxe(view)

        view.findViewById<Button>(R.id.afegirNom).setOnClickListener {
            val dades = formulari.llegir() ?: return@setOnClickListener
            val nom = view.findViewById<TextView>(R.id.nomUsuari).text.toString()
            val cotxe = dades + mapOf(
                "conductor" to correu,
                "nomConductor" to nom,
                "passatgers" to emptyList<String>(),
                "creat" to FieldValue.serverTimestamp()
            )
            it.isEnabled = false
            Transport.cotxes(titol).document(correu).set(cotxe)
                .addOnSuccessListener {
                    context?.let { c -> Toast.makeText(c, R.string.cotxe_guardat, Toast.LENGTH_SHORT).show() }
                    if (isAdded) findNavController().popBackStack()
                }
                .addOnFailureListener { _ ->
                    it.isEnabled = true
                    Transport.error(this)
                }
        }
    }
}
