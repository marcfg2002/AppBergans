package cat.copernic.bergants

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.Keep
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.fragment.findNavController
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Mostra el cotxe d'un altre membre i permet unir-s'hi o deixar-lo.
 * Les places s'actualitzen en temps real i mai se superen (transacció).
 */
@Keep
class UnirseCotxe : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? =
        inflater.inflate(R.layout.fragment_unirse_cotxe, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val titol = arguments?.getString(Transport.ARG_TITOL)
        val idCotxe = arguments?.getString(Transport.ARG_COTXE)
        val correu = Transport.correuActual()
        if (titol.isNullOrBlank() || idCotxe.isNullOrBlank() || correu == null) {
            findNavController().popBackStack()
            return
        }
        val ref = Transport.cotxes(titol).document(idCotxe)
        val boto = view.findViewById<Button>(R.id.botoUnirse)

        FormulariCotxe.carregarMembre(idCotxe, view.findViewById(R.id.nomUsuari), view.findViewById<ImageView>(R.id.imgMembre))

        val registre = ref.addSnapshotListener { doc, _ ->
            if (doc == null || !doc.exists() || this.view == null) return@addSnapshotListener
            mostrar(view, doc, correu)
        }
        viewLifecycleOwner.lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_DESTROY) registre.remove()
        })

        boto.setOnClickListener {
            val unit = it.tag == true
            Transport.canviarPlaca(this, ref.path, correu, "placesAnada",
                if (unit) R.string.cotxe_sortit else R.string.cotxe_unit)
        }
    }

    private fun mostrar(view: View, cotxe: DocumentSnapshot, correu: String) {
        val passatgers = Transport.llista(cotxe, "passatgers")
        val places = Transport.enter(cotxe, "placesAnada")
        val hora = cotxe.getString("horaAnada").orEmpty().split(":")

        view.findViewById<TextView>(R.id.numPlaces).text = "${(places - passatgers.size).coerceAtLeast(0)} / $places"
        view.findViewById<TextView>(R.id.llocUbicacio).text = cotxe.getString("ubicacio").orEmpty()
        view.findViewById<TextView>(R.id.numHora).text = hora.getOrNull(0).orEmpty()
        view.findViewById<TextView>(R.id.numMinut).text = hora.getOrNull(1).orEmpty()
        view.findViewById<TextView>(R.id.infoTornada).text =
            if (cotxe.getBoolean("teTornada") == true)
                getString(R.string.cotxe_tornada_info, cotxe.getString("horaTornada").orEmpty(), Transport.enter(cotxe, "placesTornada"))
            else getString(R.string.cotxe_sense_tornada)

        // Noms dels passatgers (si no els trobem, mostrem el correu)
        val text = view.findViewById<TextView>(R.id.llistaPassatgers)
        if (passatgers.isEmpty()) text.text = ""
        else FirebaseFirestore.getInstance().collection("Membres").whereIn("correuMembre", passatgers.take(30)).get()
            .addOnSuccessListener { membres ->
                if (this.view == null) return@addOnSuccessListener
                val noms = passatgers.map { p -> membres.documents.firstOrNull { it.id == p }?.getString("nomMembre") ?: p }
                text.text = getString(R.string.cotxe_passatgers, noms.joinToString(", "))
            }

        val unit = correu in passatgers
        view.findViewById<Button>(R.id.botoUnirse).apply {
            tag = unit
            setText(if (unit) R.string.cotxe_sortir else R.string.cotxe_unir)
            isEnabled = unit || passatgers.size < places
        }
    }
}
