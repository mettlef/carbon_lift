package com.carbonlift.app

import com.carbonlift.app.data.local.SeedCatalog
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.repository.HevyCsvImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class HevyCsvImporterTest {

    @Test
    fun detectsCsvVsJson() {
        val csvHeader = "\"title\",\"start_time\",\"end_time\",\"description\",\"exercise_title\"\n"
        assertTrue(HevyCsvImporter.looksLikeCsv("\uFEFF$csvHeader"))
        assertFalse(HevyCsvImporter.looksLikeCsv("{\"version\": 1}"))
        assertFalse(HevyCsvImporter.looksLikeCsv("   "))
    }

    @Test
    fun parsesQuotedCommasCrlfEmojiAndRepeatedExercisesInSameWorkout() {
        val csv = "\uFEFF" + listOf(
            "\"title\",\"start_time\",\"end_time\",\"description\",\"exercise_title\",\"superset_id\",\"exercise_notes\",\"set_index\",\"set_type\",\"weight_kg\",\"reps\",\"distance_km\",\"duration_seconds\",\"rpe\"",
            "\"Upper A\",\"20 Nov 2026, 12:23\",\"20 Nov 2026, 13:06\",\"\",\"Warm Up\",,\"\",0,\"normal\",,,,2067,",
            "\"Upper A\",\"20 Nov 2026, 12:23\",\"20 Nov 2026, 13:06\",\"\",\"Bench Press (Barbell)\",,\"\",0,\"warmup\",20,6,,,",
            "\"Upper A\",\"20 Nov 2026, 12:23\",\"20 Nov 2026, 13:06\",\"\",\"Bench Press (Barbell)\",,\"\",1,\"normal\",70,5,,,",
            "\"Late night workout \uD83C\uDF19\",\"11 Sep 2026, 21:26\",\"11 Sep 2026, 23:04\",\"\",\"Treadmill\",,\"Incline4,, speed 4.5\",0,\"normal\",,,2.25,1800,",
            "\"Morning workout \u2600\uFE0F\",\"25 Jun 2026, 11:32\",\"25 Jun 2026, 12:24\",\"\",\"Walking\",,\"\",0,\"normal\",,,1,840,",
            "\"Morning workout \u2600\uFE0F\",\"25 Jun 2026, 11:32\",\"25 Jun 2026, 12:24\",\"\",\"Cycling\",,\"\",0,\"normal\",,,7.4,2040,",
            "\"Morning workout \u2600\uFE0F\",\"25 Jun 2026, 11:32\",\"25 Jun 2026, 12:24\",\"\",\"Walking\",,\"\",0,\"normal\",,,0.25,240,",
            "\"Evening workout \uD83C\uDFCB\uFE0F\",\"14 Apr 2024, 17:59\",\"14 Apr 2024, 19:51\",\"\",\"Seated Cable Row - V Grip (Cable)\",,\"\",0,\"normal\",40,10,,,",
            "\"Evening workout \uD83C\uDFCB\uFE0F\",\"14 Apr 2024, 17:59\",\"14 Apr 2024, 19:51\",\"\",\"Seated Cable Row - V Grip (Cable)\",,\"\",1,\"normal\",40,10,,,",
            "\"Evening workout \uD83C\uDFCB\uFE0F\",\"14 Apr 2024, 17:59\",\"14 Apr 2024, 19:51\",\"\",\"Seated Cable Row - V Grip (Cable)\",,\"\",0,\"dropset\",50,10,,,"
        ).joinToString("\r\n")

        val workouts = HevyCsvImporter.parseHevyCsv(csv, ZoneOffset.UTC)
        assertEquals(4, workouts.size)

        // Sorted chronologically ascending (oldest first)
        assertEquals("Evening workout \uD83C\uDFCB\uFE0F", workouts[0].title)
        assertEquals("Morning workout \u2600\uFE0F", workouts[1].title)
        assertEquals("Late night workout \uD83C\uDF19", workouts[2].title)
        assertEquals("Upper A", workouts[3].title)

        // Repeated consecutive exercise resetting set_index=0 creates 2 exercise blocks
        assertEquals(2, workouts[0].exercises.size)
        assertEquals(2, workouts[0].exercises[0].sets.size)
        assertEquals(1, workouts[0].exercises[1].sets.size)
        assertEquals(SetType.NORMAL, workouts[0].exercises[1].sets[0].setType)

        // Walking -> Cycling -> Walking kept as 3 exercise blocks
        assertEquals(listOf("Walking", "Cycling", "Walking"), workouts[1].exercises.map { it.title })

        // Quoted note with double commas preserved intact
        assertEquals("Incline4,, speed 4.5", workouts[2].exercises[0].notes)
        assertEquals(2.25, workouts[2].exercises[0].sets[0].distanceKm ?: 0.0, 1e-6)
        assertEquals(1800, workouts[2].exercises[0].sets[0].durationSeconds)

        // Warmup vs Normal set types and workout duration preserved
        val upperA = workouts[3]
        assertEquals(43 * 60, upperA.durationSeconds)
        val bench = upperA.exercises[1]
        assertEquals(SetType.WARMUP, bench.sets[0].setType)
        assertEquals(SetType.NORMAL, bench.sets[1].setType)
        assertEquals(70.0, bench.sets[1].weightKg ?: 0.0, 1e-6)
        assertEquals(5, bench.sets[1].reps)
    }

    @Test
    fun decodesHevyLineBreaksOnlyInNotesAndDescriptions() {
        val csv = """
            "title","start_time","description","exercise_title","exercise_notes","set_index","reps"
            "Upper\nA","9 Nov 2026, 05:19","First\r\nSecond","Row","Sitz 8\nBrust 5\n\nGriff",0,10
            "Upper\nA","9 Nov 2026, 05:19","","Curl","Line one
            Line two, ""quoted"" here",0,8
        """.trimIndent()
        val workout = HevyCsvImporter.parseHevyCsv(csv, ZoneOffset.UTC).single()
        assertEquals("Upper\\nA", workout.title)
        assertEquals("First\nSecond", workout.description)
        assertEquals("Sitz 8\nBrust 5\n\nGriff", workout.exercises[0].notes)
        assertEquals("Line one\nLine two, \"quoted\" here", workout.exercises[1].notes)
    }

    @Test
    fun parsesImperialUnitsAndSingleDigitDates() {
        val csv = """
            "title","start_time","end_time","description","exercise_title","superset_id","exercise_notes","set_index","set_type","weight_lbs","reps","distance_miles","duration_seconds","rpe"
            "Upper A","9 Nov 2026, 05:19","9 Nov 2026, 06:00","","Bench Press (Barbell)",,"",0,"normal",220.462262,5,,,8.5
            "Run","8 Nov 2026, 07:00","8 Nov 2026, 07:30","","Running",,"",0,"normal",,,1.0,600,
        """.trimIndent()

        val workouts = HevyCsvImporter.parseHevyCsv(csv, ZoneOffset.UTC)
        assertEquals(2, workouts.size)
        val run = workouts[0]
        assertEquals(1.609344, run.exercises[0].sets[0].distanceKm ?: 0.0, 1e-3)
        val upper = workouts[1]
        assertEquals(100.0, upper.exercises[0].sets[0].weightKg ?: 0.0, 1e-3)
        assertEquals(8.5, upper.exercises[0].sets[0].rpe ?: 0.0, 1e-6)
    }

    @Test
    fun infersExerciseTypesAndMatchesSeedCatalog() {
        val seedByLower = SeedCatalog.defaultExercises.associateBy { it.name.lowercase() }

        // Exact Hevy names and legacy CarbonLift aliases match SeedCatalog entries with compatible types
        val benchCandidates = HevyCsvImporter.findCandidateSeedNames("Bench Press (Barbell)")
        val benchMatch = benchCandidates.firstNotNullOfOrNull { seedByLower[it.lowercase()] }
        assertNotNull(benchMatch)
        assertEquals("Bench Press (Barbell)", benchMatch?.name)

        val legacyBenchMatch = HevyCsvImporter.findCandidateSeedNames("Barbell Bench Press")
            .firstNotNullOfOrNull { seedByLower[it.lowercase()] }
        assertEquals("Bench Press (Barbell)", legacyBenchMatch?.name)

        val assistedPullMatch = HevyCsvImporter.findCandidateSeedNames("Pull Up (Assisted)")
            .firstNotNullOfOrNull { seedByLower[it.lowercase()] }
        assertEquals("Pull Up (Assisted)", assistedPullMatch?.name)
        assertEquals(ExerciseType.ASSISTED_BODYWEIGHT, assistedPullMatch?.exerciseType)

        // Newly added built-in Hevy exercises exist directly in SeedCatalog
        assertNotNull(seedByLower["warm up"])
        assertEquals(ExerciseType.DURATION, seedByLower["warm up"]?.exerciseType)
        assertNotNull(seedByLower["butterfly (pec deck)"])
        assertNotNull(seedByLower["hip thrust (barbell)"])
        assertNotNull(seedByLower["cable core pallof press"])

        // Custom exercise inference checks
        val isoHoldCsv = """
            "title","start_time","end_time","description","exercise_title","superset_id","exercise_notes","set_index","set_type","weight_kg","reps","distance_km","duration_seconds","rpe"
            "Lower A","19 Nov 2026, 12:27","19 Nov 2026, 13:15","","Single Leg Leg Extension Iso Hold",,"",0,"normal",56,,,40,
            "Lower A","19 Nov 2026, 12:27","19 Nov 2026, 13:15","","Warm Up",,"",0,"normal",,,,98,
            "Lower A","19 Nov 2026, 12:27","19 Nov 2026, 13:15","","Neutral Grip Pull Up",,"",0,"normal",,5,,,
            "Lower A","19 Nov 2026, 12:27","19 Nov 2026, 13:15","","Cable Ches Press",,"",0,"normal",22.5,10,,,
        """.trimIndent()
        val parsed = HevyCsvImporter.parseHevyCsv(isoHoldCsv, ZoneOffset.UTC).first()
        val isoSpec = HevyCsvImporter.inferCustomExerciseSpec(parsed.exercises[0].title, parsed.exercises[0].sets)
        assertEquals(ExerciseType.DURATION_AND_WEIGHT, isoSpec.exerciseType)
        assertEquals(MuscleGroup.QUADRICEPS, isoSpec.primaryMuscle)

        val warmUpSpec = HevyCsvImporter.inferCustomExerciseSpec(parsed.exercises[1].title, parsed.exercises[1].sets)
        assertEquals(ExerciseType.DURATION, warmUpSpec.exerciseType)
        assertEquals(MuscleGroup.FULL_BODY, warmUpSpec.primaryMuscle)

        val ngPullSpec = HevyCsvImporter.inferCustomExerciseSpec(parsed.exercises[2].title, parsed.exercises[2].sets)
        assertEquals(ExerciseType.BODYWEIGHT_REPS, ngPullSpec.exerciseType)

        val chesSpec = HevyCsvImporter.inferCustomExerciseSpec(parsed.exercises[3].title, parsed.exercises[3].sets)
        assertEquals(ExerciseType.WEIGHT_AND_REPS, chesSpec.exerciseType)
        assertEquals(Equipment.CABLE_MACHINE, chesSpec.equipment)
        assertEquals(MuscleGroup.CHEST, chesSpec.primaryMuscle)
    }
}
