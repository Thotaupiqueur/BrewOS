package dev.thotaupiqueur.brewos.ui.brew

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.domain.water.WaterImportRecord
import dev.thotaupiqueur.brewos.domain.water.WaterObservation
import dev.thotaupiqueur.brewos.domain.water.WaterParameter
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WaterPresentationTest {
    private fun observation(
        text: String,
        parameter: WaterParameter = WaterParameter.SULFATE,
        place: String? = null,
    ) = WaterObservation(parameter, text, parameter.unitCodes.first(), "2026-06-11T12:31:00Z", "S1", place)

    private fun record(vararg observations: WaterObservation) = WaterImportRecord(
        DataSource("Hub'Eau", Reliability.BIBLIOGRAPHIC), LocalDate.of(2026, 11, 28), 2026, "2023-01-01",
        observations.toList(),
    )

    private fun label(vararg observations: WaterObservation) =
        record(*observations).absentValueLabel(WaterParameter.SULFATE)

    @Test
    fun anAbsentImportedValueSaysWhy() {
        assertEquals("sous le seuil (<0,50)", label(observation("<0,50")))
        assertEquals("au-dessus du seuil (>200)", label(observation(">200")))
        assertEquals("sans valeur exploitable (N.M.)", label(observation("N.M.")))
        assertEquals("résultats différents, aucun retenu", label(observation("8"), observation("9")))
        assertEquals("aucun résultat publié", label())
    }

    /** A measured result without a stored value: the user cleared the field. */
    @Test
    fun aMeasuredResultWithoutAStoredValueIsSimplyNotFilledIn() {
        assertEquals("non renseigné", label(observation("27,9")))
    }

    @Test
    fun aPublishedResultNamesItsDateSampleAndPlace() {
        assertEquals(
            "Sulfates : « <0,50 » · 11/06/2026 · prélèvement S1 · laboratoire",
            observation("<0,50", place = "L").describe(),
        )
        assertEquals(
            "pH : « 8,0 » · 11/06/2026 · prélèvement S1 · terrain",
            observation("8,0", WaterParameter.PH, "T").describe(),
        )
        assertEquals("Sulfates : « 3 » · 11/06/2026 · prélèvement S1", observation("3").describe())
    }

    @Test
    fun theRecordNamesTheConsultationAndTheStartOfSupply() {
        assertEquals(
            "Consulté le 28/11/2026 · liste 2026 · réseau en service pour ce secteur depuis le 2023-01-01",
            record().summary(),
        )
    }
}
