package com.example.alleswiegen.utils

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

object PatchNotes {
    fun getPatchNotes(): AnnotatedString {
        return buildAnnotatedString {
            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp)) {
                append("Patch Notes\n\n")
            }
            append("\n")

            versionHeader("Version 1.20")
            bulletPoint("Bagel-Video spielt jetzt auch über den Webserver")
            bulletPoint("Spieler können im Spiel entfernt werden")
            bulletPoint("Verhindert spielbrechendes mehrfaches Zurückgehen")
            bulletPoint("Neue Wertungs-Metriken und Spieler Auswahl für den Graph")
            bulletPoint("Bagel Video nach Bagel auf Bagel")
            bulletPoint("Achievements")

            append("\n")

            versionHeader("Version 1.19")
            bulletPoint("Quick-Start-Guide eingeführt")
            bulletPoint("Zurück-Funktion")
            bulletPoint("Probleme mit dem lokalen Server überarbeitet")
            bulletPoint("Fehler bei der Item-Zuteilung behoben")

            append("\n")

            versionHeader("Version 1.18")
            bulletPoint("Feedback aus dem geschlossenen Test eingearbeitet")
            bulletPoint("Einwiegen vor und nach dem Bagel visuell überarbeitet")
            bulletPoint("Beschreibung der Punkteberechnung in den Optionen visuell & grammatikalisch überarbeitet")
            bulletPoint("Rechtschreibfehler bei der Farbpalette behoben")
            bulletPoint("Abgeschnittene UI: Reiter in Optionen, Buttons auf dem Startbildschirm und Events passen sich dynamisch an")
            bulletPoint("Zielwert-Eingabe auf ganze Zahlen (Integer) beschränkt")
            bulletPoint("UI-Tipps (Hinweise) ausblendbar & in den Spiel-Optionen steuerbar")
            bulletPoint("Doppeltes Spieleinlesen bei mehrfachem QR-Code-Scannen verhindert")
            bulletPoint("Falsche Anzeige von Ziel: 0 entfernt")
            bulletPoint("Anzeige der weggelassenen Werte bei den verschiedenen Ranking-Methoden verbessert")
            bulletPoint("Spielername verschwindet beim Eingeben nicht mehr hinter der Tastatur")
            bulletPoint("Nach dem Beenden des Scan-Vorgangs werden keine Bluetooth-Waagen mehr angezeigt")
            bulletPoint("Leerzeile bei Events entfernt")
            bulletPoint("Sortierungseinstellungen werden zwischen App-Starts gespeichert")
            bulletPoint("Animation des Gewinners am Ende hinzugefügt")
            append("\n")

            versionHeader("Version 1.17")
            bulletPoint("Kleinere Grafik-Bugs und Rechtschreibfehler behoben")
            bulletPoint("Initiale Version für den geschlossenen Test")

            append("\n")

            versionHeader("Version 1.16")
            bulletPoint("Aktives Scannen nach Waagen in der Nähe")
            bulletPoint("Webhook-HTML angepasst")

            append("\n")
            versionHeader("Version 1.15")
            bulletPoint("Lokaler Server für Multi-Handy-Nutzung eingefügt")
            bulletPoint("Farbpalette angepasst")

            append("\n")
            versionHeader("Version 1.14")
            bulletPoint("Neue Item-Logos und personalisierbare Items")
            bulletPoint("Score besser lesbar im Dark Mode")
            bulletPoint("Nachricht am Spielanfang")
            append("\n")
            versionHeader("Version 1.13")
            bulletPoint("Infos zu Items und Punkteberechnung in den Optionen eingefügt")
            bulletPoint("Verhindert, dass der Erste keinen Blauen Hopfen bekommt")

            append("\n")
            versionHeader("Version 1.12")
            bulletPoint("Einführung von Patch-Notes")
            bulletPoint("Item-Modus")
            bulletPoint("Verbessertes Spiel-Transferverhalten (CSV/QR)")
            append("\n")

            // Version 1.0.0 example
            versionHeader("Version 1.0.0")
            bulletPoint("Erste funktionale Version")

        }
    }

    private fun AnnotatedString.Builder.versionHeader(version: String) {
        withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF6200EE), fontSize = 18.sp)) {
            append("$version\n")
        }
    }

    private fun AnnotatedString.Builder.bulletPoint(text: String) {
        append("  • ")
        append("$text\n")
    }
}
