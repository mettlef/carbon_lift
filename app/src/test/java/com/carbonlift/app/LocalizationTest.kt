package com.carbonlift.app

import com.carbonlift.app.data.local.SeedCatalog
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.germanExerciseNames
import com.carbonlift.app.data.model.localizedName
import com.carbonlift.app.data.model.toInputDoubleOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class LocalizationTest {
    @Test
    fun everyBuiltInExerciseHasADistinctGermanName() {
        val catalog = SeedCatalog.defaultExercises.map { it.name }.toSet()
        assertEquals(catalog, germanExerciseNames.keys)
        val names = germanExerciseNames.values.map { it.trim().lowercase(Locale.GERMAN) }
        assertEquals(emptyList<String>(), names.filter { it.isBlank() })
        assertEquals(emptyMap<String, Int>(), names.groupingBy { it }.eachCount().filterValues { it > 1 })
    }

    @Test
    fun exerciseNamesFollowLanguageWithoutRenamingCustomExercisesOrStoredData() {
        val exercise = Exercise(
            name = "Lat Pulldown (Cable)",
            equipment = Equipment.CABLE_MACHINE,
            primaryMuscle = MuscleGroup.LATS,
            exerciseType = ExerciseType.WEIGHT_AND_REPS
        )
        withLocale(Locale.GERMANY) {
            assertEquals("Latzug (Kabelzug)", exercise.localizedName)
            assertEquals("Lat Pulldown (Cable)", exercise.name)
            assertEquals(exercise.name, exercise.copy(isCustom = true).localizedName)
            Locale.setDefault(Locale.ENGLISH)
            assertEquals(exercise.name, exercise.localizedName)
        }
    }

    @Test
    fun decimalInputsRoundTripAcrossKeyboardLayouts() = withLocale(Locale.GERMANY) {
        assertEquals("12,75", UnitFormatter.formatNumber(12.75))
        assertEquals(12.75, "12,75".toInputDoubleOrNull())
        assertEquals(12.75, "12.75".toInputDoubleOrNull())
        assertNull("12,7.5".toInputDoubleOrNull())
    }

    @Test
    fun prefilledDecimalsRoundTripWithLocalizedDigits() = withLocale(Locale.forLanguageTag("ar-EG")) {
        assertEquals(12.75, UnitFormatter.formatNumber(12.75).toInputDoubleOrNull())
    }

    private fun withLocale(locale: Locale, test: () -> Unit) {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(locale)
            test()
        } finally {
            Locale.setDefault(previous)
        }
    }
}
