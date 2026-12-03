package cat.copernic.bergants

import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot

/**
 * Gestiona la resposta "Vinc / No vinc" d'un assaig o d'una actuació.
 *
 * Les respostes es guarden a la subcol·lecció `Assistencia` del document
 * (per exemple `Assajos/{títol}/Assistencia/{correu}`), una per membre.
 * Els comptadors s'actualitzen en temps real i l'administrador pot veure
 * qui ve, ordenat per alçada d'espatlles per muntar les pinyes.
 */
object Assistencia {

    const val ASSAJOS = "Assajos"
    const val ACTUACIONS = "Actuacions"

    private val bd = FirebaseFirestore.getInstance()

    private data class Resposta(val nom: String, val ve: Boolean, val espatlles: Double?)

    /**
     * Connecta els botons i textos de la pantalla amb les respostes de Firestore.
     *
     * @param coleccio [ASSAJOS] o [ACTUACIONS]
     * @param titol identificador del document (el títol)
     * @param admin si és true, tocar els comptadors mostra la llista de qui ve i qui no
     */
    fun configurar(
        fragment: Fragment,
        coleccio: String,
        titol: String,
        botoVinc: ImageView,
        botoNoVinc: ImageView,
        textVinc: TextView,
        textNoVinc: TextView,
        admin: Boolean
    ) {
        if (titol.isBlank()) return
        val correu = Firebase.auth.currentUser?.email ?: return
        val respostes = bd.collection(coleccio).document(titol).collection("Assistencia")
        var darrerSnapshot: QuerySnapshot? = null

        val registre = respostes.addSnapshotListener { snapshot, _ ->
            if (snapshot == null || fragment.view == null) return@addSnapshotListener
            darrerSnapshot = snapshot
            val vinc = snapshot.documents.count { it.getBoolean("ve") == true }
            val noVinc = snapshot.documents.count { it.getBoolean("ve") == false }
            textVinc.text = fragment.getString(R.string.assistencia_vinc_n, vinc)
            textNoVinc.text = fragment.getString(R.string.assistencia_novinc_n, noVinc)

            // Ressalta la resposta de l'usuari actual
            val meva = snapshot.documents.firstOrNull { it.id == correu }?.getBoolean("ve")
            botoVinc.alpha = if (meva == false) 0.35f else 1f
            botoNoVinc.alpha = if (meva == true) 0.35f else 1f
        }

        // Deixem d'escoltar quan es destrueix la vista
        fragment.viewLifecycleOwner.lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_DESTROY) registre.remove()
        })

        botoVinc.setOnClickListener { respondre(fragment, coleccio, titol, correu, true) }
        botoNoVinc.setOnClickListener { respondre(fragment, coleccio, titol, correu, false) }

        if (admin) {
            textVinc.setOnClickListener { mostrarLlista(fragment, darrerSnapshot) }
            textNoVinc.setOnClickListener { mostrarLlista(fragment, darrerSnapshot) }
        }
    }

    private fun respondre(fragment: Fragment, coleccio: String, titol: String, correu: String, ve: Boolean) {
        // Guardem també el nom i l'alçada perquè l'administrador no hagi de fer més consultes
        bd.collection("Membres").document(correu).get()
            .addOnCompleteListener { membre ->
                val doc = membre.result
                val dades = hashMapOf(
                    "correu" to correu,
                    "nom" to (doc?.getString("nomMembre") ?: correu),
                    "espatlles" to (doc?.getString("alcadaEspatlles") ?: ""),
                    "ve" to ve,
                    "actualitzat" to FieldValue.serverTimestamp()
                )
                bd.collection(coleccio).document(titol).collection("Assistencia").document(correu)
                    .set(dades)
                    .addOnSuccessListener {
                        fragment.context?.let {
                            Toast.makeText(it, R.string.assistencia_guardada, Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener {
                        fragment.context?.let {
                            Toast.makeText(it, R.string.assistencia_error, Toast.LENGTH_SHORT).show()
                        }
                    }
            }
    }

    private fun mostrarLlista(fragment: Fragment, snapshot: QuerySnapshot?) {
        val context = fragment.context ?: return
        val respostes = snapshot?.documents.orEmpty().map {
            Resposta(
                nom = it.getString("nom") ?: it.id,
                ve = it.getBoolean("ve") == true,
                espatlles = it.getString("espatlles")?.replace(',', '.')?.toDoubleOrNull()
            )
        }
        if (respostes.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.assistencia_ningu)
                .setPositiveButton(R.string.tancar, null)
                .show()
            return
        }

        val venen = respostes.filter { it.ve }
            .sortedByDescending { it.espatlles ?: 0.0 }
            .joinToString("\n") { r -> "• ${r.nom}" + (r.espatlles?.let { " — ${formatar(it)} cm" } ?: "") }
        val noVenen = respostes.filter { !it.ve }.joinToString("\n") { "• ${it.nom}" }

        val text = buildString {
            append(context.getString(R.string.assistencia_llista_vinc)).append('\n')
            append(venen.ifEmpty { "—" })
            append("\n\n").append(context.getString(R.string.assistencia_llista_novinc)).append('\n')
            append(noVenen.ifEmpty { "—" })
        }
        AlertDialog.Builder(context)
            .setMessage(text)
            .setPositiveButton(R.string.tancar, null)
            .show()
    }

    private fun formatar(valor: Double): String =
        if (valor % 1.0 == 0.0) valor.toInt().toString() else valor.toString()
}
