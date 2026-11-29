package de.owanzeige.app.util

import de.owanzeige.app.data.local.TatDataEntity
import de.owanzeige.app.data.local.WitnessEntity
import org.json.JSONObject

/**
 * JavaScript-Helfer zum Befüllen des Stadt-Formulars mit Zeugen- und Tatdaten.
 *
 * SCOPING (wichtig, beide Bereiche haben z. B. "Straße und Hausnummer"):
 *  - Zeugen-Daten duerfen NUR in den Kasten/Section "Zeugendaten" des Formulars.
 *  - Tat-/Fahrzeugdaten duerfen NUR auf die Formularseite, deren Titel der
 *    Kategorie-Titel ist (z. B. "Falschparken"), und dort NUR ausserhalb des
 *    Zeugendaten-Kastens.
 *
 * Ablauf (best-effort – nie feste sitzungsabhaengige Feldnamen):
 *  1. [buildInjectButtonScript] injiziert nach dem Laden einer passenden Seite
 *     einen Button „Automatisch Füllen“.
 *  2. Erst der Klick darauf befuellt die Felder. NIEMALS automatisches Absenden.
 *  3. [buildFillScript] ist der manuelle Fallback (Button in der App-Karte).
 */
object FormFillHelper {

    /** Werte als JSON-Objekt (escapet korrekt für den Einsatz im JS-Code). */
    private fun dataJson(witness: WitnessEntity, tatData: TatDataEntity?): String {
        val json = JSONObject()
            .put("vorname", witness.vorname)
            .put("familienname", witness.familienname)
            .put("geburtsdatum", witness.geburtsdatum)
            .put("plz", witness.plz)
            .put("ort", witness.ort)
            .put("witnessAdresse", witness.strasseHausnummer)
        if (tatData != null) {
            json.put("tatAdresse", tatData.adresse)
                .put("tatzeit", tatData.tatzeit)
                .put("fahrzeugArt", tatData.fahrzeugArt)
                .put("hersteller", tatData.hersteller)
                .put("farbe", tatData.farbe)
                .put("kennzeichen", tatData.kennzeichen)
                .put("tatbestand", tatData.tatbestand)
        }
        return json.toString()
    }

    /** Die eigentliche Füll-Logik als JS. */
    private fun fillCoreJs(): String = """
        var owRules = [
            { key: 'vorname',          group: 'w', re: /vorname|first\s*name|given\s*name/i },
            { key: 'familienname',     group: 'w', re: /familien\s*name|nachname|last\s*name|surname|(^|[^a-z])name([^a-z]|\${'$'})/i },
            { key: 'geburtsdatum',     group: 'w', re: /geburts\s*datum|geburtstag|gebdat|birthday|date.?of.?birth/i },
            { key: 'plz',              group: 'w', re: /plz|postleitzahl|zip/i },
            { key: 'ort',              group: 'w', re: /(^|[^a-z])(ort|wohnort|stadt|city)([^a-z]|\${'$'})/i },
            { key: 'witnessAdresse',   group: 'w', re: /strasse|stra\u00dfe|hausnummer|hausnr|street|address/i },
            { key: 'tatAdresse',       group: 't', re: /adresse der tat|tatort|tatadresse|strasse|stra\u00dfe|hausnummer|hausnr|street|address/i },
            // Tatzeit -> Gruppe "Datum und Uhrzeit *" (getrennte Felder Datum/HH/MM).
            // negativer Lookahead: "Datum und Uhrzeit (bis)" wird NICHT befuellt.
            { key: 'tatzeit',          group: 't', datetime: true, re: /(tatzeit|feststellung|wann|zeitpunkt|time|datum[^|]*uhrzeit)(?![^|]*\bbis\b)/i },
            { key: 'fahrzeugArt',      group: 't', re: /fahrzeugart|fahrzeugtyp|art des fahrzeugs|vehicle type/i },
            { key: 'hersteller',       group: 't', re: /hersteller|marke|fabrikat|brand|manufacturer/i },
            { key: 'farbe',            group: 't', re: /farbe|color|lackierung/i },
            { key: 'kennzeichen',      group: 't', re: /kennzeichen|kfz|amtl.*kennzeichen|license|plate/i },
            { key: 'tatbestand',        group: 't', re: /tatbestand|vorwurf|vergehen|offense/i }
        ];
        var owSkipTypes = { hidden:1, submit:1, button:1, checkbox:1, radio:1, file:1, password:1 };
        function owHaystack(el) {
            var parts = [el.name, el.id, el.placeholder,
                         el.getAttribute('aria-label'), el.getAttribute('data-name')];
            if (el.labels) {
                for (var i = 0; i < el.labels.length; i++) parts.push(el.labels[i].textContent);
            }
            var wrap = el.closest('label');
            if (wrap) parts.push(wrap.textContent);
            return parts.join(' ');
        }
        function owSetVal(f, val) {
            f.value = val;
            f.dispatchEvent(new Event('input',  { bubbles: true }));
            f.dispatchEvent(new Event('change', { bubbles: true }));
        }
        // "TT.MM.JJJJ HH:MM" -> {date, hour, minute}
        function owSplitDateTime(v) {
            var m = /^(\d{1,2}\.\d{1,2}\.\d{2,4})[ T](\d{1,2}):(\d{2})/.exec(v.trim());
            if (m) return { date: m[1], hour: m[2], minute: m[3] };
            var d = /^(\d{1,2}\.\d{1,2}\.\d{2,4})/.exec(v.trim());
            if (d) return { date: d[1], hour: '', minute: '' };
            return null;
        }
        // Fuellt die getrennten HH-/MM-Felder derselben Feldgruppe wie das Datumsfeld.
        function owFillDateTimeGroup(el, dt) {
            var container = el.closest('fieldset, .form-group, .row, li, section, td') || el.parentElement;
            if (!container) return;
            var inputs = Array.prototype.slice.call(container.querySelectorAll('input'));
            var hourRe = /(stunde|hour|\bhh\b)/i;
            var minRe = /(minute|minuten|\bmin\b|\bmm\b)/i;
            var hourDone = false, minDone = false;
            for (var i = 0; i < inputs.length; i++) {
                var f = inputs[i];
                if (f === el) continue;
                var t = (f.getAttribute('type') || '').toLowerCase();
                if (owSkipTypes[t] || f.offsetParent === null) continue;
                var h = owHaystack(f);
                if (!hourDone && hourRe.test(h)) { owSetVal(f, dt.hour); hourDone = true; continue; }
                if (!minDone && minRe.test(h)) { owSetVal(f, dt.minute); minDone = true; continue; }
            }
            // Fallback: positional nach dem Datumsfeld (erstes = Stunde, zweites = Minute).
            if ((!hourDone || !minDone) && dt.hour) {
                var seenSelf = false, pos = 0;
                for (var j = 0; j < inputs.length; j++) {
                    var f2 = inputs[j];
                    if (f2 === el) { seenSelf = true; continue; }
                    if (!seenSelf) continue;
                    var t2 = (f2.getAttribute('type') || '').toLowerCase();
                    if (owSkipTypes[t2] || f2.offsetParent === null) continue;
                    if (pos === 0 && !hourDone) { owSetVal(f2, dt.hour); hourDone = true; }
                    else if (pos === 1 && !minDone) { owSetVal(f2, dt.minute); minDone = true; }
                    else if (pos >= 2) break;
                    pos++;
                }
            }
        }
        // Befuellt eine Feldliste mit den Regeln einer Gruppe.
        function owFillFields(data, group, fields, keys) {
            var filled = 0;
            for (var i = 0; i < fields.length; i++) {
                var el = fields[i];
                var type = (el.getAttribute('type') || '').toLowerCase();
                if (owSkipTypes[type]) continue;
                if (el.offsetParent === null) continue;
                var h = owHaystack(el);
                for (var r = 0; r < owRules.length; r++) {
                    if (owRules[r].group !== group) continue;
                    if (owRules[r].re.test(h)) {
                        var v = data[owRules[r].key];
                        if (!v) break;
                        if (el.tagName === 'SELECT') {
                            for (var o = 0; o < el.options.length; o++) {
                                var opt = el.options[o];
                                if (opt.value === v || opt.text.toLowerCase().indexOf(v.toLowerCase()) >= 0) {
                                    el.selectedIndex = o;
                                    break;
                                }
                            }
                            el.dispatchEvent(new Event('input',  { bubbles: true }));
                            el.dispatchEvent(new Event('change', { bubbles: true }));
                        } else {
                            var idName = (el.name + ' ' + el.id).toLowerCase();
                            var looksTimePart =
                                /(stunde|hour|\bhh\b|minute|minuten|\bmin\b|\bmm\b)/i.test(idName) ||
                                el.type === 'time' ||
                                /(^|\s)(hh|mm)(\s|${'$'})/i.test(el.placeholder || '');
                            if (owRules[r].datetime && looksTimePart) continue; // macht owFillDateTimeGroup
                            var dt = owRules[r].datetime ? owSplitDateTime(v) : null;
                            var looksDate = el.type === 'date' ||
                                /(datum|date|tt\.mm\.jjjj)/i.test(idName) ||
                                /(datum|date)/i.test(h);
                            var dateOnly = looksDate && !looksTimePart;
                            if (dt && dateOnly) {
                                var g = el.closest('fieldset, .form-group, .row, li, section, td') || el.parentElement;
                                if (g && g.__owDtDone) continue; // Gruppe schon befuellt
                                if (g) g.__owDtDone = true;
                                owSetVal(el, dt.date);          // nur das Datum ins Datumsfeld
                                if (dt.hour) owFillDateTimeGroup(el, dt); // HH/MM separat
                            } else {
                                owSetVal(el, v);
                            }
                        }
                        filled++;
                        keys.push(owRules[r].key);
                        break;
                    }
                }
            }
            return filled;
        }
        // Findet den Kasten/Section "Zeugendaten" (Ueberschrift) und liefert den Container.
        function owFindWitnessContainer() {
            var els = document.querySelectorAll('h1,h2,h3,h4,h5,h6,legend,summary,strong,b,.panel-heading,.card-header,.ui-accordion-header');
            for (var i = 0; i < els.length; i++) {
                var t = (els[i].textContent || '').trim().toLowerCase();
                if (t.indexOf('zeugendaten') >= 0 || t === 'zeuge' || t.indexOf('zeuge') === 0) {
                    return els[i].closest('fieldset,section,.panel,.card,details,li') || els[i].parentElement;
                }
            }
            return null;
        }
        // Befuellt geSCOPED: Zeugen nur im Zeugendaten-Kasten, Tat nur ausserhalb und
        // nur wenn der Seitentitel den Kategorie-Titel enthaelt.
        function owFill(data, witness, tat, categoryTitle) {
            var pageText = (document.title + ' ' + (document.body ? document.body.innerText : '')).toLowerCase();
            var witContainer = owFindWitnessContainer();
            var all = document.querySelectorAll('input, textarea, select');
            var keys = [];
            var filled = 0;
            if (witness && witContainer) {
                filled += owFillFields(data, 'w', witContainer.querySelectorAll('input, textarea, select'), keys);
            }
            if (tat && (!categoryTitle || pageText.indexOf(categoryTitle.toLowerCase()) >= 0)) {
                var tatFields = [];
                for (var i = 0; i < all.length; i++) {
                    if (witContainer && witContainer.contains(all[i])) continue; // nicht im Zeugen-Kasten
                    tatFields.push(all[i]);
                }
                filled += owFillFields(data, 't', tatFields, keys);
            }
            return filled + '|' + keys.join(',');
        }
    """.trimIndent()

    /**
     * Manueller Fallback (Button in der App-Karte): befuellt die aktuelle Seite
     * geSCOPED (Zeugen nur im Zeugendaten-Kasten, Tat nur ausserhalb + nur auf der
     * Seite mit Kategorie-Titel). Rückgabe: "<Anzahl>|<keys>".
     */
    fun buildFillScript(witness: WitnessEntity, tatData: TatDataEntity?, categoryTitle: String? = null): String {
        val cat = categoryTitle?.let { JSONObject.quote(it) } ?: "null"
        return """
        (function() {
            var data = ${dataJson(witness, tatData)};
            var catTitle = $cat;
            ${fillCoreJs()}
            return owFill(data, true, true, catTitle);
        })();
    """.trimIndent()
    }

    /**
     * Injiziert auf einer passenden Seite einen Button „Automatisch Füllen“.
     * Erst der Klick darauf befuellt die Felder (geSCOPED, siehe owFill).
     * Rückgabe: 'skip|' (keine passende Seite), 'exists|' (schon injiziert), 'ok|'.
     */
    fun buildInjectButtonScript(witness: WitnessEntity, tatData: TatDataEntity?, categoryTitle: String? = null): String {
        val cat = categoryTitle?.let { JSONObject.quote(it.lowercase()) } ?: "null"
        return """
        (function() {
            var pageText = (document.title + ' ' + (document.body ? document.body.innerText : '')).toLowerCase();
            var catTitle = $cat;
            var isWitnessPage = pageText.indexOf('zeugendaten') >= 0 || pageText.indexOf('zeuge') >= 0;
            var isCatPage = catTitle && pageText.indexOf(catTitle) >= 0;
            var isTatPage = pageText.indexOf('tatbestand') >= 0 || pageText.indexOf('tatort') >= 0
                            || pageText.indexOf('fahrzeug') >= 0 || pageText.indexOf('tathergang') >= 0;
            if (!isWitnessPage && !isCatPage && !isTatPage) { return 'skip|'; }
            if (document.getElementById('ow-anzeige-autofill')) { return 'exists|'; }
            var data = ${dataJson(witness, tatData)};
            ${fillCoreJs()}
            var btn = document.createElement('button');
            btn.id = 'ow-anzeige-autofill';
            btn.type = 'button';
            btn.textContent = 'Automatisch Füllen';
            btn.style.cssText = 'display:inline-block;margin:8px 0;padding:10px 16px;background:#1b5e20;color:#ffffff;border:none;border-radius:6px;font-size:14px;cursor:pointer;';
            btn.onclick = function() {
                var res = owFill(data, true, true, catTitle);
                var n = parseInt(res.split('|')[0], 10) || 0;
                btn.textContent = n > 0
                    ? 'Übernommen: ' + n + ' Feld(er) – bitte prüfen'
                    : 'Keine passenden Felder gefunden';
            };
            // Button bei der passenden Ueberschrift einfuegen.
            var target = null;
            var els = document.querySelectorAll('h1,h2,h3,h4,h5,h6,legend,summary,strong,b,.panel-heading,.card-header,.ui-accordion-header');
            for (var i = 0; i < els.length; i++) {
                var t = (els[i].textContent || '').trim().toLowerCase();
                if (t.indexOf('zeugendaten') >= 0 || t.indexOf('tatbestand') >= 0 ||
                    t.indexOf('tatort') >= 0 || t.indexOf('tathergang') >= 0 ||
                    (catTitle && t.indexOf(catTitle) >= 0)) { target = els[i]; break; }
            }
            if (target) {
                var details = target.closest('details');
                var box = details || target.closest('fieldset,section,.panel,.card,li') || target.parentElement;
                box.insertBefore(btn, target.nextSibling);
            } else {
                var form = document.querySelector('form');
                (form || document.body).insertBefore(btn, (form || document.body).firstChild);
            }
            return 'ok|';
        })();
    """.trimIndent()
    }
}
