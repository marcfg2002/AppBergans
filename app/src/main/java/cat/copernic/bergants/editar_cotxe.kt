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
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.firebase.firestore.SetOptions

/**
 * Permet al conductor modificar o eliminar el seu cotxe d'una actuació.
 * Els passatgers ja apuntats es mantenen en editar.
 */
@Keep
class editar_cotxe : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? =
        inflater.inflate(R.layout.fragment_editar_cotxe, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val titol = arguments?.getString(Transport.ARG_TITOL)
        val correu = Transport.correuActual()
        if (titol.isNullOrBlank() || correu == null) {
            findNavController().popBackStack()
            return
        }
        // Només el conductor pot editar el seu cotxe
        val ref = Transport.cotxes(titol).document(correu)

        FormulariCotxe.carregarMembre(correu, view.findViewById<TextView>(R.id.nomUsuari), view.findViewById<ImageView>(R.id.imgMembre))
        val formulari = FormulariCotxe(view)
        ref.get().addOnSuccessListener { doc -> if (doc.exists() && view.isAttachedToWindow) formulari.carregar(doc) }

        view.findViewById<Button>(R.id.editar).apply {
            setText(R.string.guardar)
            setOnClickListener { boto ->
                val dades = formulari.llegir() ?: return@setOnClickListener
                boto.isEnabled = false
                ref.set(dades, SetOptions.merge())
                    .addOnSuccessListener {
                        context?.let { c -> Toast.makeText(c, R.string.cotxe_guardat, Toast.LENGTH_SHORT).show() }
                        if (isAdded) findNavController().popBackStack()
                    }
                    .addOnFailureListener {
                        boto.isEnabled = true
                        Transport.error(this@editar_cotxe)
                    }
            }
        }

        view.findViewById<ImageView>(R.id.fotoPaperera).setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setMessage(R.string.cotxe_eliminar_confirmar)
                .setPositiveButton(R.string.eliminar) { _, _ ->
                    ref.delete()
                        .addOnSuccessListener {
                            context?.let { c -> Toast.makeText(c, R.string.cotxe_eliminat, Toast.LENGTH_SHORT).show() }
                            if (isAdded) findNavController().popBackStack()
                        }
                        .addOnFailureListener { Transport.error(this) }
                }
                .setNegativeButton(R.string.cancelar, null)
                .show()
        }
    }
}
