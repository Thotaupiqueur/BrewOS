package dev.thotaupiqueur.brewos.ui.brew

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.ui.beer.BeerGlass
import dev.thotaupiqueur.brewos.ui.home.sessionFill
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import dev.thotaupiqueur.brewos.sound.LocalSounds
import dev.thotaupiqueur.brewos.sound.SoundEffect
import dev.thotaupiqueur.brewos.ui.theme.BadgeTone
import dev.thotaupiqueur.brewos.ui.theme.LocalDarkTheme
import dev.thotaupiqueur.brewos.ui.theme.badgeColors
import dev.thotaupiqueur.brewos.core.calculation.ForcedCarbonationCalculator
import dev.thotaupiqueur.brewos.core.calculation.ForcedCarbonationInput
import dev.thotaupiqueur.brewos.core.calculation.PrimingCalculator
import dev.thotaupiqueur.brewos.core.calculation.PrimingInput
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.Temperature
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.domain.brew.BrewStep
import dev.thotaupiqueur.brewos.domain.brew.Conditioning
import dev.thotaupiqueur.brewos.domain.brew.FermentationEntry
import dev.thotaupiqueur.brewos.domain.brew.Measurement
import dev.thotaupiqueur.brewos.domain.brew.MeasurementKind
import dev.thotaupiqueur.brewos.domain.brew.PackagingMethod
import dev.thotaupiqueur.brewos.domain.brew.RecalibrationProposal
import dev.thotaupiqueur.brewos.domain.recipe.Estimate
import dev.thotaupiqueur.brewos.ui.components.ConfirmDialog
import dev.thotaupiqueur.brewos.ui.components.MeasureRow
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SelectField
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.recipes.FormField
import dev.thotaupiqueur.brewos.ui.recipes.NumberInput
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.measurement
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.delay

private val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.FRANCE)

internal fun Instant.display(): String = DATE_TIME.format(atZone(ZoneId.systemDefault()))

private fun clock(seconds: Long): String = "%d:%02d".format(Locale.FRANCE, seconds / 60, seconds % 60)

/** A value of a measurement kind, in base units. */
private fun value(kind: MeasurementKind, number: Double, formatter: QuantityFormatter): String =
    if (kind.unit == "SG") NumberInput.gravityText(Math.round(number * 1000) / 1000.0)
    else formatter.measure(number, kind.unit, maxDecimals = 2)

private fun range(kind: MeasurementKind, range: ValueRange, formatter: QuantityFormatter): String {
    val low = range.min ?: return formatter.range(range) { value(kind, it, formatter) }
    val high = range.max ?: return formatter.range(range) { value(kind, it, formatter) }
    return if (low == high) value(kind, low, formatter)
    else "${value(kind, low, formatter)} à ${value(kind, high, formatter)}"
}

data class SessionActions(
    /** Applies a change to the stored brew. */
    val update: ((BrewSession) -> BrewSession) -> Unit,
    val applyRecalibration: (RecalibrationProposal) -> Unit,
    val delete: () -> Unit,
    val back: () -> Unit,
)

@Composable
fun SessionScreen(
    session: BrewSession,
    formatter: QuantityFormatter,
    /** Null when the equipment no longer exists, or when the catalogue is unavailable. */
    proposals: List<RecalibrationProposal>?,
    errorMessage: String?,
    onDismissError: () -> Unit,
    actions: SessionActions,
) {
    var confirmAdvance by rememberSaveable { mutableStateOf(false) }
    var confirmDeletion by rememberSaveable { mutableStateOf(false) }
    ScreenScaffold(session.recipe.name, actions.back, errorMessage = errorMessage, onDismissError = onDismissError) {
        ScrollingColumn {
            SessionProgress(session)
            SupportingText(
                "Brassin du ${session.startedAt.display()} · étape : ${session.status.label}" +
                    "\nMatériel : ${session.equipment?.name ?: "non précisé"}",
            )
            val next = BrewStatus.entries.getOrNull(session.status.ordinal + 1)
            if (next != null) SecondaryAction("Passer à : ${next.label}") { confirmAdvance = true }

            SectionHeader("Jour de brassage")
            SupportingText(
                "Les minuteurs se calculent à partir de l'heure : ils restent justes après une mise en " +
                    "arrière-plan. BrewOS n'envoie aucune alarme : réglez-en une à part.",
            )
            Steps(session, actions)

            Measurements(session, formatter, actions)

            if (session.status >= BrewStatus.FERMENTING) Fermentation(session, formatter, actions)
            if (session.status >= BrewStatus.CONDITIONING) ConditioningSection(session, formatter, actions)

            EstimateCardView(
                calculationCard("Alcool d'après les mesures", session.measuredAlcohol(formatter)) {
                    formatter.numberRange(it, "% vol", maxDecimals = 1)
                },
            )

            RecalibrationSection(proposals, formatter, actions)

            SectionHeader("Supprimer")
            SecondaryAction("Supprimer ce brassin") { confirmDeletion = true }
        }
    }
    if (confirmAdvance) {
        val next = BrewStatus.entries.getOrNull(session.status.ordinal + 1)
        ConfirmDialog(
            title = "Passer à : ${next?.label} ?",
            message = "Il n'est pas possible de revenir à l'étape précédente.",
            confirmLabel = "Confirmer",
            dismissLabel = "Annuler",
            onConfirm = {
                confirmAdvance = false
                actions.update { it.advance(Instant.now()) }
            },
            onDismiss = { confirmAdvance = false },
        )
    }
    if (confirmDeletion) {
        ConfirmDialog(
            title = "Supprimer ce brassin ?",
            message = "Ses mesures et son suivi seront effacés.",
            confirmLabel = "Supprimer",
            dismissLabel = "Annuler",
            onConfirm = {
                confirmDeletion = false
                actions.delete()
            },
            onDismiss = { confirmDeletion = false },
        )
    }
}

/**
 * Where the brew stands: an empty-coloured glass graduated at each stage boundary, poured to the
 * share of stages passed, and the stage rail. The brew screen computes no colour, so none is drawn.
 */
@Composable
private fun SessionProgress(session: BrewSession) {
    val stage = "Étape ${session.status.ordinal + 1} sur 4 : ${session.status.label}"
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BeerGlass(null, fill = sessionFill(session), height = 76.dp, description = stage, marks = STAGE_MARKS)
        BrewStageRail(session, Modifier.weight(1f))
    }
}

@Composable
private fun Steps(session: BrewSession, actions: SessionActions) {
    var now by remember { mutableStateOf(Instant.now()) }
    val sounds = LocalSounds.current
    val latest by rememberUpdatedState(session)
    val running = session.steps.any { it.remainingSeconds(now) != null }
    LaunchedEffect(running) {
        while (running) {
            val before = now
            now = Instant.now()
            // A chime when a timer reaches zero while the screen is open; there is no alarm otherwise (A-031).
            val reached = latest.steps.any { step ->
                (step.remainingSeconds(before) ?: 0) > 0 && (step.remainingSeconds(now) ?: 1) <= 0
            }
            if (reached) sounds.play(SoundEffect.TIMER_DONE)
            delay(1000)
        }
    }
    fun change(step: BrewStep, transform: (BrewStep, Instant) -> BrewStep) {
        val instant = Instant.now()
        now = instant
        actions.update { current ->
            val latest = current.steps.find { it.id == step.id } ?: return@update current
            current.updateStep(transform(latest, instant), instant)
        }
    }
    session.steps.forEach { step ->
        val done = step.completedAt != null
        // Fixed colours: they do not follow the beer accent.
        val checked = badgeColors(BadgeTone.CHECKED, LocalDarkTheme.current)
        val background by animateColorAsState(
            if (done) checked.container else MaterialTheme.colorScheme.surfaceContainerLow,
            label = "step",
        )
        Surface(
            color = background,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l, vertical = Spacing.xs)
                .animateContentSize(),
        ) {
            StepContent(step, now, checked.content) { transform -> change(step, transform) }
        }
    }
}

@Composable
private fun StepContent(
    step: BrewStep,
    now: Instant,
    doneColor: Color,
    change: ((BrewStep, Instant) -> BrewStep) -> Unit,
) {
    Column(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(step.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            // The check pops in when the step is confirmed; the words say it without the colour.
            AnimatedVisibility(visible = step.completedAt != null, enter = scaleIn() + fadeIn(), exit = fadeOut()) {
                Text("✓ Fait", style = MaterialTheme.typography.labelLarge, color = doneColor)
            }
        }
        Text(step.detail, style = MaterialTheme.typography.bodyMedium)
        step.remainingSeconds(now)?.let {
            Text(
                if (it > 0) "Reste ${clock(it)}" else "Temps écoulé depuis ${clock(-it)}",
                style = MaterialTheme.typography.measurement,
            )
        }
        if (step.completedAt == null) {
            if (step.plannedMinutes != null && step.startedAt == null) {
                TextButton(onClick = { change { s, at -> s.start(at) } }) {
                    Text("Démarrer le minuteur de ${step.plannedMinutes} min")
                }
            }
            val sounds = LocalSounds.current
            TextButton(
                onClick = {
                    change { s, at -> s.complete(at) }
                    sounds.play(SoundEffect.STEP_DONE)
                },
            ) { Text("Marquer comme fait") }
        }
        if (step.startedAt != null || step.completedAt != null) {
            TextButton(onClick = { change { s, _ -> s.reset() } }) { Text("Réinitialiser l'étape") }
        }
    }
}

@Composable
private fun Measurements(session: BrewSession, formatter: QuantityFormatter, actions: SessionActions) {
    var kind by rememberSaveable { mutableStateOf(MeasurementKind.MASH_TEMPERATURE) }
    var text by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    if (session.planned.isNotEmpty()) {
        SectionHeader("Prévu et mesuré")
        session.planned.forEach { (planned, expected) ->
            val measured = session.latest(planned)?.let { value(planned, it.value, formatter) } ?: "non mesuré"
            SupportingText("${planned.label}\nPrévu : ${range(planned, expected, formatter)}\nMesuré : $measured")
        }
    }
    SectionHeader("Mesures")
    SupportingText("Saisie en L, °C, min et SG, densités déjà corrigées de la température.")
    SelectField("Mesure", MeasurementKind.entries.map { it to it.label }, kind) { kind = it }
    FormField("Valeur (${kind.unit})", text, { text = it }, keyboardType = KeyboardType.Decimal)
    FormField("Remarque sur la mesure", note, { note = it })
    Problems(listOfNotNull(error))
    SecondaryAction("Enregistrer la mesure", enabled = NumberInput.parse(text) != null) {
        val number = NumberInput.parse(text) ?: return@SecondaryAction
        val measurement = Measurement(UUID.randomUUID().toString(), kind, number, Instant.now(), note.trim())
        error = try {
            session.record(measurement)
            actions.update { it.record(measurement) }
            text = ""
            note = ""
            null
        } catch (invalid: InvalidInputException) {
            invalid.message
        }
    }
    session.measurements.sortedByDescending { it.recordedAt }.forEach { measurement ->
        MeasureRow(measurement.kind.label, value(measurement.kind, measurement.value, formatter))
        SupportingText(listOf(measurement.recordedAt.display(), measurement.note).filter { it.isNotEmpty() }.joinToString(" · "))
        TextButton(
            onClick = { actions.update { it.removeMeasurement(measurement.id, Instant.now()) } },
            modifier = Modifier.padding(horizontal = Spacing.s),
        ) { Text("Retirer cette mesure") }
    }
}

@Composable
private fun Fermentation(session: BrewSession, formatter: QuantityFormatter, actions: SessionActions) {
    var gravity by rememberSaveable { mutableStateOf("") }
    var temperature by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    fun readable(text: String) = text.isBlank() || NumberInput.parse(text) != null

    SectionHeader("Suivi de la fermentation")
    FermentationChart(fermentationSeries(session), formatter)
    session.fermentation.forEach { entry ->
        SupportingText(
            listOfNotNull(
                entry.recordedAt.display(),
                entry.gravity?.let { value(MeasurementKind.FINAL_GRAVITY, it, formatter) },
                entry.temperatureC?.let { formatter.measure(it, "°C", maxDecimals = 1) },
                entry.note.ifEmpty { null },
            ).joinToString(" · "),
        )
    }
    FormField("Densité relevée (SG)", gravity, { gravity = it }, keyboardType = KeyboardType.Decimal)
    FormField("Température relevée (°C)", temperature, { temperature = it }, keyboardType = KeyboardType.Decimal)
    FormField("Observation", note, { note = it })
    SupportingText("La densité finale se confirme dans « Mesures » quand vous la jugez stable.")
    Problems(listOfNotNull(error))
    SecondaryAction("Ajouter au suivi", enabled = readable(gravity) && readable(temperature)) {
        val entry = FermentationEntry(
            UUID.randomUUID().toString(), Instant.now(), NumberInput.parse(gravity),
            NumberInput.parse(temperature), note.trim(),
        )
        error = try {
            session.log(entry)
            actions.update { it.log(entry) }
            gravity = ""
            temperature = ""
            note = ""
            null
        } catch (invalid: InvalidInputException) {
            invalid.message
        }
    }
}

@Composable
private fun ConditioningSection(session: BrewSession, formatter: QuantityFormatter, actions: SessionActions) {
    val stored = session.conditioning
    var method by rememberSaveable(stored) { mutableStateOf(stored?.method ?: PackagingMethod.KEG_FORCED) }
    var co2 by rememberSaveable(stored) { mutableStateOf(NumberInput.text(stored?.targetCo2Volumes)) }
    var temperature by rememberSaveable(stored) { mutableStateOf(NumberInput.text(stored?.temperatureC)) }
    var note by rememberSaveable(stored) { mutableStateOf(stored?.note.orEmpty()) }
    val measured = session.latest(MeasurementKind.PACKAGED_VOLUME)?.value
    val liters = measured ?: session.recipe.packagedVolumeLiters

    SectionHeader("Conditionnement")
    SelectField("Méthode", PackagingMethod.entries.map { it to it.label }, method) { method = it }
    FormField("CO₂ visé au conditionnement (volumes)", co2, { co2 = it }, keyboardType = KeyboardType.Decimal)
    FormField("Température de la bière (°C)", temperature, { temperature = it }, keyboardType = KeyboardType.Decimal)
    FormField("Notes de conditionnement", note, { note = it })
    val volumes = NumberInput.parse(co2)
    val celsius = NumberInput.parse(temperature)?.let(Temperature::celsius)
    val card = when (method) {
        PackagingMethod.KEG_FORCED -> estimateCard(
            "Pression au détendeur",
            safely { ForcedCarbonationCalculator(formatter).calculate(ForcedCarbonationInput(celsius, volumes)) },
        ) { formatter.pressure(it, showsReference = true) }
        PackagingMethod.BOTTLE_PRIMING -> estimateCard(
            "Sucre à ajouter",
            safely {
                PrimingCalculator(formatter)
                    .calculate(PrimingInput(celsius, volumes, liters?.let(Volume::liters)))
            },
        ) { formatter.measure(it.sucroseGrams, "g", maxDecimals = 0) + " de saccharose" }
    }
    EstimateCardView(card)
    if (method == PackagingMethod.BOTTLE_PRIMING && liters != null) {
        SupportingText(
            "Volume utilisé : " + formatter.measure(liters, "L", maxDecimals = 1) +
                if (measured != null) " (mesuré)" else " (prévu par la recette : mesurez-le)",
        )
    }
    SecondaryAction("Enregistrer le conditionnement") {
        val conditioning = Conditioning(
            method, stored?.startedAt ?: Instant.now(), volumes, NumberInput.parse(temperature), note.trim(),
        )
        actions.update { it.copy(conditioning = conditioning, updatedAt = Instant.now()) }
    }
}

private fun <T> safely(
    calculation: () -> dev.thotaupiqueur.brewos.core.calculation.CalculationResult<T>,
): Estimate<T> = try {
    Estimate.Result(calculation())
} catch (error: InvalidInputException) {
    Estimate.Invalid(error.issues)
}

@Composable
private fun RecalibrationSection(
    proposals: List<RecalibrationProposal>?,
    formatter: QuantityFormatter,
    actions: SessionActions,
) {
    var pending by remember { mutableStateOf<RecalibrationProposal?>(null) }
    SectionHeader("Recalibrage du matériel")
    if (proposals == null) {
        SupportingText("Indisponible : le matériel de ce brassin n'existe plus ou le catalogue est illisible.")
        return
    }
    SupportingText("Rien n'est modifié sans votre confirmation.")
    proposals.forEach { proposal ->
        val result = proposal.result
        val card = if (result == null) {
            EstimateCard(proposal.field.label, invalid = proposal.issues.map { it.message })
        } else {
            calculationCard(proposal.field.label, result) {
                formatter.measure(it, proposal.field.unit, maxDecimals = 2)
            }
        }
        EstimateCardView(card)
        if (proposal.proposedValue != null) {
            SecondaryAction("Appliquer au matériel : ${proposal.field.label}") { pending = proposal }
        }
    }
    pending?.let { proposal ->
        val current = proposal.current?.let { formatter.measure(it.value, proposal.field.unit) } ?: "non renseigné"
        val proposed = formatter.measure(checkNotNull(proposal.proposedValue), proposal.field.unit)
        ConfirmDialog(
            title = "Modifier le matériel ?",
            message = "${proposal.field.label} : $current remplacé par $proposed, d'après les mesures d'un seul brassin.",
            confirmLabel = "Modifier",
            dismissLabel = "Annuler",
            onConfirm = {
                pending = null
                actions.applyRecalibration(proposal)
            },
            onDismiss = { pending = null },
        )
    }
}
