package com.carbonlift.app

import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.germanExerciseNames
import com.carbonlift.app.ui.screens.exercise.ExerciseQuery
import com.carbonlift.app.ui.screens.exercise.ExerciseSearchEntry
import com.carbonlift.app.ui.screens.exercise.SearchLabels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSearchTest {
    private val labels = SearchLabels { id ->
        when (id) {
            R.string.barbell -> "Barbell Langhantel"
            R.string.chest -> "Chest Brust"
            R.string.triceps -> "Triceps Trizeps"
            R.string.arms -> "Arms Arme"
            R.string.upper_back -> "Upper Back Oberer Rücken"
            R.string.muscle_back -> "Back Rücken"
            else -> ""
        }
    }

    private val bench = Exercise(
        name = "Bench Press (Barbell)",
        equipment = Equipment.BARBELL,
        primaryMuscle = MuscleGroup.CHEST,
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        exerciseType = ExerciseType.WEIGHT_AND_REPS
    )

    @Test
    fun acceptsBothLanguagesAndMixedTermsIncludingSecondaryMuscles() {
        val entry = ExerciseSearchEntry(bench, labels)
        for (text in listOf("bench press", "BANKDRÜCKEN", "bankdruecken", "chest Langhantel",
                "brust barbell", "triceps", "Trizeps", "arms", "bb pecs")) {
            assertTrue(text, entry.score(ExerciseQuery(text)) > 0)
        }
        assertEquals(0, entry.score(ExerciseQuery("chest dumbbell")))
    }

    @Test
    fun exactNamesOutrankPartialMatchesInEitherLanguage() {
        val exact = ExerciseSearchEntry(bench, labels)
        val other = ExerciseSearchEntry(bench.copy(name = "Incline Bench Press (Barbell)", lastUsedAt = 1), labels)
        for (text in listOf("Bench Press (Barbell)", "Bankdrücken (Langhantel)")) {
            val query = ExerciseQuery(text)
            assertTrue(exact.score(query) > other.score(query))
        }
    }

    @Test
    fun visiblePrefixWinsWhenBothNamesMatchThePrefix() {
        val fly = ExerciseSearchEntry(bench.copy(name = "Rear Delt Reverse Fly (Cable)"), labels,
            displayName = "Reverse Fliegende (Kabelzug)")
        val lunge = ExerciseSearchEntry(bench.copy(name = "Reverse Lunge", lastUsedAt = 1), labels,
            displayName = "Ausfallschritt rückwärts")
        val query = ExerciseQuery("reverse")
        assertTrue(lunge.score(query) > 0)
        assertTrue(fly.score(query) > lunge.score(query))
    }

    @Test
    fun primaryMuscleOutranksIncidentalNameSubstrings() {
        val row = ExerciseSearchEntry(bench.copy(name = "Row", primaryMuscle = MuscleGroup.UPPER_BACK), labels)
        val kickback = ExerciseSearchEntry(bench.copy(name = "Kickback", primaryMuscle = MuscleGroup.TRICEPS,
            lastUsedAt = 1), labels)
        val press = ExerciseSearchEntry(bench, labels)
        val back = ExerciseQuery("back")
        val ruecken = ExerciseQuery("Rücken")
        assertTrue(row.score(back) > kickback.score(back))
        assertTrue(row.score(ruecken) > press.score(ruecken))
    }

    @Test
    fun musclePickersRecognizeBothLanguagesAndGroupNames() {
        for (text in listOf("back", "upper back", "ruecken", "Oberer Rücken")) {
            assertTrue(text, labels.matchesMuscle(MuscleGroup.UPPER_BACK, ExerciseQuery(text)))
        }
        assertFalse(labels.matchesMuscle(MuscleGroup.UPPER_BACK, ExerciseQuery("chest")))
    }

    @Test
    fun reverseNamesRetainGermanSearchAliases() {
        assertFalse(germanExerciseNames.values.any { it.contains("umgekehrt", ignoreCase = true) })
        assertEquals("Reverse Fliegende (Kabelzug)", germanExerciseNames["Rear Delt Reverse Fly (Cable)"])
        val entry = ExerciseSearchEntry(bench.copy(name = "Rear Delt Reverse Fly (Cable)"), labels)
        for (text in listOf("reverse fly", "reverse fliegende", "umgekehrt", "umgekehrte fliegende")) {
            assertTrue(text, entry.score(ExerciseQuery(text)) > 0)
        }
    }

    @Test
    fun customExerciseDoesNotInheritTranslationFromIdenticallyNamedCatalogItem() {
        val entry = ExerciseSearchEntry(bench.copy(isCustom = true), labels)
        assertEquals(0, entry.score(ExerciseQuery("bankdrücken")))
        assertTrue(entry.score(ExerciseQuery("bench trizeps")) > 0)
    }
}
