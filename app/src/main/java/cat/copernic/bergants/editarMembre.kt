package cat.copernic.bergants

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.Keep
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import coil.load
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage

/**
 * Pantalla de l'administrador per editar o eliminar un membre.
 * Rep el correu del membre (identificador del document a `Membres`) com a argument.
 */
@Keep
class editarMembre : Fragment() {

    companion object {
        const val ARG_CORREU = "correuMembre"
    }

    private val bd = FirebaseFirestore.getInstance()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? =
        inflater.inflate(R.layout.fragment_editar_membre, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val correu = arguments?.getString(ARG_CORREU)
        if (correu.isNullOrBlank()) {
            findNavController().popBackStack()
            return
        }
        val ref = bd.collection("Membres").document(correu)

        val nom = view.findViewById<EditText>(R.id.nomMembre)
        val malnom = view.findViewById<EditText>(R.id.malnomMembre)
        val admin = view.findViewById<Switch>(R.id.adminMembre)
        val espatlles = view.findViewById<EditText>(R.id.espatllesMembre)
        val mans = view.findViewById<EditText>(R.id.mansMembre)
        val correuCamp = view.findViewById<EditText>(R.id.correuMembre)
        val adreca = view.findViewById<EditText>(R.id.adrecaMembre)
        val telefon = view.findViewById<EditText>(R.id.telefonMembre)
        val alta = view.findViewById<EditText>(R.id.altaMembre)
        val rol = view.findViewById<EditText>(R.id.rolMembre)

        // El correu és l'identificador del compte: no es pot canviar des d'aquí.
        correuCamp.setText(correu)
        correuCamp.isEnabled = false
        // Tampoc la contrasenya d'un altre usuari (Firebase Auth no ho permet des de l'app).
        view.findViewById<EditText>(R.id.passwordOkMembre).apply {
            isEnabled = false
            hint = getString(R.string.membre_contrasenya_no_editable)
        }

        FirebaseStorage.getInstance().reference.child("imatge/membre/$correu").downloadUrl
            .addOnSuccessListener { url -> view.findViewById<ImageView>(R.id.imgMembre).load(url) }

        ref.get().addOnSuccessListener { doc ->
            if (this.view == null || !doc.exists()) return@addOnSuccessListener
            nom.setText(doc.getString("nomMembre"))
            malnom.setText(doc.getString("malnom"))
            admin.isChecked = doc.getBoolean("adminMembre") == true
            espatlles.setText(doc.getString("alcadaEspatlles"))
            mans.setText(doc.getString("alcadaMans"))
            adreca.setText(doc.getString("adrecaMembre"))
            telefon.setText(doc.getString("telefonMembre"))
            alta.setText(doc.getString("altaMembre"))
            rol.setText(doc.getString("rolMembre"))
        }.addOnFailureListener { Transport.error(this) }

        view.findViewById<Button>(R.id.botoEditarMembre).apply {
            setText(R.string.guardar)
            setOnClickListener { boto ->
                if (nom.text.isBlank()) {
                    nom.error = getString(R.string.parametres)
                    return@setOnClickListener
                }
                boto.isEnabled = false
                val dades = hashMapOf<String, Any>(
                    "nomMembre" to nom.text.toString().trim(),
                    "malnom" to malnom.text.toString().trim(),
                    "adminMembre" to admin.isChecked,
                    "alcadaEspatlles" to espatlles.text.toString().trim(),
                    "alcadaMans" to mans.text.toString().trim(),
                    "adrecaMembre" to adreca.text.toString().trim(),
                    "telefonMembre" to telefon.text.toString().trim(),
                    "altaMembre" to alta.text.toString().trim(),
                    "rolMembre" to rol.text.toString().trim()
                )
                ref.set(dades, SetOptions.merge())
                    .addOnSuccessListener {
                        context?.let { c -> Toast.makeText(c, R.string.membre_guardat, Toast.LENGTH_SHORT).show() }
                        if (isAdded) findNavController().popBackStack()
                    }
                    .addOnFailureListener {
                        boto.isEnabled = true
                        Transport.error(this@editarMembre)
                    }
            }
        }

        view.findViewById<Button>(R.id.botoEliminarMembre).setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setMessage(R.string.membre_eliminar_confirmar)
                .setPositiveButton(R.string.eliminar) { _, _ ->
                    ref.delete()
                        .addOnSuccessListener {
                            // La foto és opcional: si no existeix, no passa res
                            FirebaseStorage.getInstance().reference.child("imatge/membre/$correu").delete()
                            context?.let { c -> Toast.makeText(c, R.string.membre_eliminat, Toast.LENGTH_SHORT).show() }
                            if (isAdded) findNavController().popBackStack()
                        }
                        .addOnFailureListener { Transport.error(this) }
                }
                .setNegativeButton(R.string.cancelar, null)
                .show()
        }
    }
}
