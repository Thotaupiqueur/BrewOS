package dev.thotaupiqueur.brewos.ui.brew

import dev.thotaupiqueur.brewos.domain.water.PublishedResult
import dev.thotaupiqueur.brewos.domain.water.WaterImportRecord
import dev.thotaupiqueur.brewos.domain.water.WaterObservation
import dev.thotaupiqueur.brewos.domain.water.WaterParameter
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private fun LocalDate.french(): String = DAY.format(this)

/** Why an imported profile has no value for [parameter]. */
internal fun WaterImportRecord.absentValueLabel(parameter: WaterParameter): String {
    val published = observationsOf(parameter)
    val first = published.firstOrNull() ?: return "aucun résultat publié"
    if (published.map { it.result to it.unitCode }.distinct().size > 1) return "résultats différents, aucun retenu"
    return when (first.result) {
        is PublishedResult.BelowThreshold -> "sous le seuil (${first.publishedText})"
        is PublishedResult.AboveThreshold -> "au-dessus du seuil (${first.publishedText})"
        PublishedResult.NotUsable -> "sans valeur exploitable (${first.publishedText})"
        is PublishedResult.Measured -> "non renseigné"
    }
}

/** One published result, as published. */
internal fun WaterObservation.describe(): String {
    val place = when (analysisPlaceCode) {
        "T" -> "terrain"
        "L" -> "laboratoire"
        else -> null
    }
    return listOfNotNull(
        "${parameter.label} : « $publishedText »", sampledOn.french(), "prélèvement $sampleCode", place,
    ).joinToString(" · ")
}

internal fun WaterImportRecord.summary(): String = listOfNotNull(
    "Consulté le ${consultedOn.french()}",
    listedYear?.let { "liste $it" },
    supplySince?.let { "réseau en service pour ce secteur depuis le $it" },
).joinToString(" · ")
