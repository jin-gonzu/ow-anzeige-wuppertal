package de.owanzeige.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SmokeFree
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Toys
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Explicit
import androidx.compose.ui.graphics.vector.ImageVector
import de.owanzeige.app.data.model.CategoryIcon

/**
 * Ordnet jedem Kategorie-Icon-Schlüssel ein konkretes Material-Icon zu.
 * So bleibt das Datenmodell (CategoryIcon) frei von UI-Abhängigkeiten.
 */
fun CategoryIcon.toImageVector(): ImageVector = when (this) {
    CategoryIcon.FALSCHPARKEN -> Icons.Filled.DirectionsCar
    CategoryIcon.VERKEHR -> Icons.Filled.Traffic
    CategoryIcon.LAERM -> Icons.AutoMirrored.Filled.VolumeUp
    CategoryIcon.MUELL -> Icons.Filled.Delete
    CategoryIcon.RATTEN -> Icons.Filled.BugReport
    CategoryIcon.SPIELPLATZ -> Icons.Filled.Toys
    CategoryIcon.TIERHALTUNG -> Icons.Filled.Pets
    CategoryIcon.NICHTRAUCHER -> Icons.Filled.SmokeFree
    CategoryIcon.JUGENDSCHUTZ -> Icons.Filled.Explicit
    CategoryIcon.LADENSCHLUSS -> Icons.Filled.Storefront
    CategoryIcon.GASTSTAETTEN -> Icons.Filled.Restaurant
    CategoryIcon.GEWERBE -> Icons.Filled.Business
    CategoryIcon.HANDWERK -> Icons.Filled.Handyman
    CategoryIcon.PREISAUSZEICHNUNG -> Icons.Filled.LocalOffer
    CategoryIcon.SCHWARZARBEIT -> Icons.Filled.MoneyOff
    CategoryIcon.WINTERDIENST -> Icons.Filled.AcUnit
    CategoryIcon.BAUM -> Icons.Filled.Forest
    CategoryIcon.SONSTIGES -> Icons.Filled.MoreHoriz
}
