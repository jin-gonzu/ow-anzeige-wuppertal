package de.owanzeige.app.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast

/**
 * Hilfsfunktion: kopiert Text in die Zwischenablage des Systems.
 * Der Nutzer kann den Text dann im offiziellen Formular per „Einfügen“ übernehmen.
 *
 * Hinweis: Das SCHREIBEN in die Zwischenablage braucht keine Berechtigung.
 * (Das automatische AUSLESEN durch Apps ist ab Android 10 eingeschränkt –
 * hier lesen wir nichts aus, wir schreiben nur.)
 */
object ClipboardHelper {

    fun copy(context: Context, text: String, label: String = "OW-Anzeige Notiz") {
        val clipboard =
            context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(
            context,
            "In die Zwischenablage kopiert – im Formular „Einfügen“ wählen.",
            Toast.LENGTH_LONG
        ).show()
    }
}
