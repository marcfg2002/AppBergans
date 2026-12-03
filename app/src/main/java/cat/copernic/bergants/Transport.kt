package cat.copernic.bergants

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Transport d'una actuació: autocar de la colla i cotxes compartits.
 *
 * Estructura a Firestore:
 * - `Actuacions/{títol}/Autocar/{punt de sortida}`: ubicacioBus, horariBus, placesBus, passatgers[]
 * - `Actuacions/{títol}/Cotxes/{correu del conductor}`: veure [Cotxe]
 */
object Transport {

    const val ARG_TITOL = "titolActuacio"
    const val ARG_COTXE = "cotxeId"

    private val bd = FirebaseFirestore.getInstance()

    fun actuacio(titol: String) = bd.collection("Actuacions").document(titol)
    fun cotxes(titol: String) = actuacio(titol).collection("Cotxes")
    private fun autocars(titol: String) = actuacio(titol).collection("Autocar")

    fun correuActual(): String? = Firebase.auth.currentUser?.email

    /** Places d'un camp que pot estar guardat com a text ("40") o com a número. */
    fun enter(doc: DocumentSnapshot, camp: String): Int =
        (doc.get(camp) as? Number)?.toInt() ?: doc.getString(camp)?.trim()?.toIntOrNull() ?: 0

    @Suppress("UNCHECKED_CAST")
    fun llista(doc: DocumentSnapshot, camp: String): List<String> =
        (doc.get(camp) as? List<String>).orEmpty()

    // ---------------------------------------------------------------- Autocar

    /** Mostra els autocars de l'actuació i permet reservar o anul·lar una plaça. */
    fun mostrarAutocar(fragment: Fragment, titol: String) {
        val context = fragment.context ?: return
        val correu = correuActual() ?: return
        autocars(titol).get().addOnSuccessListener { resultat ->
            if (fragment.context == null) return@addOnSuccessListener
            val busos = resultat.documents
            if (busos.isEmpty()) {
                AlertDialog.Builder(context)
                    .setMessage(R.string.autocar_cap)
                    .setPositiveButton(R.string.tancar, null)
                    .show()
                return@addOnSuccessListener
            }
            if (busos.size == 1) {
                mostrarUnAutocar(fragment, busos[0], correu)
            } else {
                val noms = busos.map { "${it.getString("ubicacioBus")} · ${it.getString("horariBus")}" }.toTypedArray()
                AlertDialog.Builder(context)
                    .setTitle(R.string.info_autocar)
                    .setItems(noms) { _, i -> mostrarUnAutocar(fragment, busos[i], correu) }
                    .setNegativeButton(R.string.tancar, null)
                    .show()
            }
        }.addOnFailureListener { error(fragment) }
    }

    private fun mostrarUnAutocar(fragment: Fragment, bus: DocumentSnapshot, correu: String) {
        val context = fragment.context ?: return
        val places = enter(bus, "placesBus")
        val passatgers = llista(bus, "passatgers")
        val reservat = correu in passatgers
        val missatge = context.getString(
            R.string.autocar_info,
            bus.getString("ubicacioBus").orEmpty(),
            bus.getString("horariBus").orEmpty(),
            (places - passatgers.size).coerceAtLeast(0),
            places
        )
        AlertDialog.Builder(context)
            .setTitle(R.string.info_autocar)
            .setMessage(missatge)
            .setPositiveButton(if (reservat) R.string.autocar_anular else R.string.autocar_reservar) { _, _ ->
                canviarPlaca(fragment, bus.reference.path, correu, "placesBus",
                    if (reservat) R.string.autocar_anulat else R.string.autocar_reservat)
            }
            .setNegativeButton(R.string.tancar, null)
            .show()
    }

    /**
     * Afegeix o treu l'usuari de la llista `passatgers` d'un document dins d'una transacció,
     * de manera que mai se superin les places encara que dues persones reservin alhora.
     */
    fun canviarPlaca(fragment: Fragment, ruta: String, correu: String, campPlaces: String, missatgeOk: Int,
                     despres: (() -> Unit)? = null) {
        val ref = bd.document(ruta)
        bd.runTransaction { tx ->
            val doc = tx.get(ref)
            val passatgers = llista(doc, "passatgers")
            when {
                correu in passatgers -> tx.update(ref, "passatgers", FieldValue.arrayRemove(correu))
                passatgers.size >= enter(doc, campPlaces) -> throw SenseLlocException()
                else -> tx.update(ref, "passatgers", FieldValue.arrayUnion(correu))
            }
            null
        }.addOnSuccessListener {
            fragment.context?.let { Toast.makeText(it, missatgeOk, Toast.LENGTH_SHORT).show() }
            despres?.invoke()
        }.addOnFailureListener { e ->
            val context = fragment.context ?: return@addOnFailureListener
            val missatge = if (e is SenseLlocException || e.cause is SenseLlocException) R.string.sense_places else R.string.error_generic
            Toast.makeText(context, missatge, Toast.LENGTH_SHORT).show()
        }
    }

    class SenseLlocException : Exception()

    // ----------------------------------------------------------------- Cotxes

    /** Llista els cotxes de l'actuació. Obre el teu cotxe per editar-lo o un altre per unir-t'hi. */
    fun mostrarCotxes(fragment: Fragment, titol: String) {
        val context = fragment.context ?: return
        val correu = correuActual() ?: return
        cotxes(titol).get().addOnSuccessListener { resultat ->
            if (fragment.context == null) return@addOnSuccessListener
            val llista = resultat.documents.sortedBy { it.getString("horaAnada") }
            val teCotxe = llista.any { it.id == correu }
            val items = llista.map { cotxe ->
                val lliures = (enter(cotxe, "placesAnada") - llista(cotxe, "passatgers").size).coerceAtLeast(0)
                val nom = if (cotxe.id == correu) context.getString(R.string.cotxe_meu) else cotxe.getString("nomConductor").orEmpty()
                context.getString(R.string.cotxe_item, nom, cotxe.getString("ubicacio").orEmpty(),
                    cotxe.getString("horaAnada").orEmpty(), lliures)
            }.toTypedArray()

            val dialeg = AlertDialog.Builder(context).setTitle(R.string.cotxes_titol)
            if (items.isEmpty()) dialeg.setMessage(R.string.cotxes_cap)
            else dialeg.setItems(items) { _, i ->
                val cotxe = llista[i]
                val desti = if (cotxe.id == correu) R.id.editar_cotxe_fragment else R.id.unirse_cotxe_fragment
                navegar(fragment, desti, bundleOf(ARG_TITOL to titol, ARG_COTXE to cotxe.id))
            }
            if (!teCotxe) dialeg.setPositiveButton(R.string.cotxe_afegir_meu) { _, _ ->
                navegar(fragment, R.id.afegir_cotxe_fragment, bundleOf(ARG_TITOL to titol))
            }
            dialeg.setNegativeButton(R.string.tancar, null).show()
        }.addOnFailureListener { error(fragment) }
    }

    private fun navegar(fragment: Fragment, desti: Int, args: Bundle) {
        if (fragment.isAdded) fragment.findNavController().navigate(desti, args)
    }

    fun error(fragment: Fragment) {
        fragment.context?.let { Toast.makeText(it, R.string.error_generic, Toast.LENGTH_SHORT).show() }
    }
}
