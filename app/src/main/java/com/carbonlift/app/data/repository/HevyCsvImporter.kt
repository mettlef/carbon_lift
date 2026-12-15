package com.carbonlift.app.data.repository

import androidx.annotation.StringRes
import com.carbonlift.app.R
import com.carbonlift.app.data.local.SeedCatalog
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.SetType
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale
import kotlin.math.roundToInt

internal class CsvFormatException(
    @StringRes val messageId: Int,
    vararg val arguments: Any
) : IllegalArgumentException()

data class CsvImportSummary(
    val workoutsImported: Int,
    val workoutsSkippedDuplicates: Int,
    val setsImported: Int,
    val customExercisesCreated: Int
)

internal data class ParsedHevySet(
    val setType: SetType,
    val weightKg: Double?,
    val reps: Int?,
    val distanceKm: Double?,
    val durationSeconds: Int?,
    val rpe: Double?
)

internal data class ParsedHevyExercise(
    val title: String,
    val notes: String,
    val sets: List<ParsedHevySet>
)

internal data class ParsedHevyWorkout(
    val title: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val durationSeconds: Int,
    val description: String,
    val exercises: List<ParsedHevyExercise>
)

internal data class InferredExerciseSpec(
    val name: String,
    val equipment: Equipment,
    val primaryMuscle: MuscleGroup,
    val secondaryMuscles: List<MuscleGroup>,
    val exerciseType: ExerciseType
)

object HevyCsvImporter {
    private const val KG_TO_LBS = 2.20462262
    private const val KM_TO_MI = 0.62137119

    private val dateFormatters: List<DateTimeFormatter> = listOf(
        DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMM yyyy, HH:mm").toFormatter(Locale.ENGLISH),
        DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMM yyyy, HH:mm:ss").toFormatter(Locale.ENGLISH),
        DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMM yyyy, h:mm a").toFormatter(Locale.ENGLISH),
        DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMM yyyy HH:mm").toFormatter(Locale.ENGLISH),
        DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMM yyyy h:mm a").toFormatter(Locale.ENGLISH),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm", Locale.US)
    )

    // Canonical SeedCatalog names (now Hevy-aligned) for common variants/older CSV titles
    private val hevyToSeedAliases: Map<String, String> = mapOf(
        "bench press (barbell)" to "Bench Press (Barbell)",
        "bench press - wide grip (barbell)" to "Bench Press - Wide Grip (Barbell)",
        "rope jump" to "Jump Rope",
        "seated cable row - bar grip" to "Seated Cable Row - Bar Grip",
        "seated cable row - v grip (cable)" to "Seated Cable Row - V Grip (Cable)",
        "neutral grip pull up" to "Pull Up (Neutral Grip)"
    )

    fun looksLikeCsv(rawText: String): Boolean {
        val trimmed = rawText.trimStart('\uFEFF').trimStart()
        if (trimmed.isEmpty() || trimmed.startsWith("{") || trimmed.startsWith("[")) return false
        val firstLine = trimmed.lineSequence().firstOrNull()?.lowercase(Locale.US) ?: return false
        return firstLine.contains("start_time") && firstLine.contains("exercise_title")
    }

    // Hevy exports embedded line breaks as text. Quoted CSV can also contain real line breaks.
    private fun decodeNote(value: String): String = value
        .replace("\\r\\n", "\n")
        .replace("\\n", "\n")
        .replace("\r\n", "\n")

    internal fun parseCsvRows(rawText: String): List<List<String>> {
        val text = rawText.trimStart('\uFEFF')
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') {
                            i++
                        }
                        currentRow.add(field.toString())
                        field.setLength(0)
                        if (currentRow.any { it.isNotEmpty() }) {
                            rows.add(currentRow)
                        }
                        currentRow = mutableListOf()
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        if (currentRow.any { it.isNotEmpty() }) {
                            rows.add(currentRow)
                        }
                        currentRow = mutableListOf()
                    }
                    else -> field.append(c)
                }
            }
            i++
        }

        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            if (currentRow.any { it.isNotEmpty() }) {
                rows.add(currentRow)
            }
        }
        return rows
    }

    internal fun parseHevyTimestampMillis(
        raw: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        runCatching { return Instant.parse(cleaned).toEpochMilli() }
        for (formatter in dateFormatters) {
            runCatching {
                val ldt = LocalDateTime.parse(cleaned, formatter)
                return ldt.atZone(zoneId).toInstant().toEpochMilli()
            }
        }
        return null
    }

    internal fun parseHevyCsv(
        rawCsv: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<ParsedHevyWorkout> {
        val rows = parseCsvRows(rawCsv)
        if (rows.size < 2) {
            throw CsvFormatException(R.string.csv_empty)
        }

        val header = rows.first().mapIndexed { index, col ->
            col.trim().lowercase(Locale.US) to index
        }.toMap()

        val titleIdx = header["title"]
            ?: throw CsvFormatException(R.string.csv_missing_column, "title")
        val startIdx = header["start_time"]
            ?: throw CsvFormatException(R.string.csv_missing_column, "start_time")
        val exerciseIdx = header["exercise_title"]
            ?: throw CsvFormatException(R.string.csv_missing_column, "exercise_title")

        val endIdx = header["end_time"]
        val descIdx = header["description"]
        val notesIdx = header["exercise_notes"]
        val setIndexIdx = header["set_index"]
        val setTypeIdx = header["set_type"]
        val weightKgIdx = header["weight_kg"]
        val weightLbsIdx = header["weight_lbs"]
        val repsIdx = header["reps"]
        val distanceKmIdx = header["distance_km"]
        val distanceMilesIdx = header["distance_miles"] ?: header["distance_mi"]
        val durationIdx = header["duration_seconds"]
        val rpeIdx = header["rpe"]

        data class WorkoutKey(val title: String, val startRaw: String, val endRaw: String)

        class MutableExerciseBlock(
            val title: String,
            var notes: String = "",
            val sets: MutableList<ParsedHevySet> = mutableListOf(),
            var lastSetIndex: Int? = null
        )

        class MutableWorkoutBuilder(
            val title: String,
            val startedAtMillis: Long,
            val endedAtMillis: Long,
            var description: String = "",
            val exercises: MutableList<MutableExerciseBlock> = mutableListOf()
        )

        val workouts = LinkedHashMap<WorkoutKey, MutableWorkoutBuilder>()

        for (rowIdx in 1 until rows.size) {
            val row = rows[rowIdx]
            fun col(idx: Int?): String = if (idx != null && idx in row.indices) row[idx].trim() else ""

            val workoutTitle = col(titleIdx).ifEmpty { "Workout" }
            val startRaw = col(startIdx)
            val endRaw = col(endIdx)
            val startedAtMillis = parseHevyTimestampMillis(startRaw, zoneId)
                ?: throw CsvFormatException(R.string.csv_invalid_start, startRaw, rowIdx + 1)
            val parsedEndMillis = parseHevyTimestampMillis(endRaw, zoneId)
            val endedAtMillis = if (parsedEndMillis != null && parsedEndMillis >= startedAtMillis) {
                parsedEndMillis
            } else {
                startedAtMillis
            }

            val key = WorkoutKey(workoutTitle, startRaw, endRaw)
            val workoutBuilder = workouts.getOrPut(key) {
                MutableWorkoutBuilder(
                    title = workoutTitle,
                    startedAtMillis = startedAtMillis,
                    endedAtMillis = endedAtMillis,
                    description = col(descIdx)
                )
            }
            val rowDesc = col(descIdx)
            if (workoutBuilder.description.isEmpty() && rowDesc.isNotEmpty()) {
                workoutBuilder.description = rowDesc
            }

            val exerciseTitle = col(exerciseIdx)
            if (exerciseTitle.isEmpty()) continue

            val setIndex = col(setIndexIdx).toIntOrNull()
            val exNote = col(notesIdx)

            val lastBlock = workoutBuilder.exercises.lastOrNull()
            val startsNewBlock = lastBlock == null ||
                !lastBlock.title.equals(exerciseTitle, ignoreCase = false) ||
                (setIndex != null && lastBlock.lastSetIndex != null && setIndex <= lastBlock.lastSetIndex!!)

            val block = if (startsNewBlock) {
                MutableExerciseBlock(title = exerciseTitle, notes = exNote).also {
                    workoutBuilder.exercises.add(it)
                }
            } else {
                lastBlock!!.also {
                    if (it.notes.isEmpty() && exNote.isNotEmpty()) {
                        it.notes = exNote
                    }
                }
            }
            block.lastSetIndex = setIndex

            val rawSetType = col(setTypeIdx).lowercase(Locale.US)
            val setType = if (rawSetType == "warmup") SetType.WARMUP else SetType.NORMAL

            val weightKg = col(weightKgIdx).toDoubleOrNull()
                ?: col(weightLbsIdx).toDoubleOrNull()?.let { it / KG_TO_LBS }
            val reps = col(repsIdx).toIntOrNull()
                ?: col(repsIdx).toDoubleOrNull()?.roundToInt()
            val distanceKm = col(distanceKmIdx).toDoubleOrNull()
                ?: col(distanceMilesIdx).toDoubleOrNull()?.let { it / KM_TO_MI }
            val durationSeconds = col(durationIdx).toIntOrNull()
                ?: col(durationIdx).toDoubleOrNull()?.roundToInt()
            val rpe = col(rpeIdx).toDoubleOrNull()

            block.sets.add(
                ParsedHevySet(
                    setType = setType,
                    weightKg = weightKg,
                    reps = reps,
                    distanceKm = distanceKm,
                    durationSeconds = durationSeconds,
                    rpe = rpe
                )
            )
        }

        return workouts.values
            .filter { it.exercises.isNotEmpty() }
            .map { builder ->
                val computedDuration = ((builder.endedAtMillis - builder.startedAtMillis) / 1000L)
                    .toInt()
                    .coerceAtLeast(0)
                val fallbackDuration = builder.exercises.sumOf { ex ->
                    ex.sets.sumOf { it.durationSeconds ?: 0 }
                }
                val durationSec = if (computedDuration > 0) computedDuration else fallbackDuration
                val finalEnd = if (builder.endedAtMillis > builder.startedAtMillis) {
                    builder.endedAtMillis
                } else {
                    builder.startedAtMillis + durationSec * 1000L
                }
                ParsedHevyWorkout(
                    title = builder.title,
                    startedAtMillis = builder.startedAtMillis,
                    endedAtMillis = finalEnd,
                    durationSeconds = durationSec,
                    description = decodeNote(builder.description),
                    exercises = builder.exercises.map { ex ->
                        ParsedHevyExercise(
                            title = ex.title,
                            notes = decodeNote(ex.notes),
                            sets = ex.sets
                        )
                    }
                )
            }
            .sortedBy { it.startedAtMillis }
    }

    internal fun findCandidateSeedNames(hevyTitle: String): List<String> {
        val trimmed = hevyTitle.trim()
        val lower = trimmed.lowercase(Locale.US)
        val candidates = linkedSetOf<String>()
        candidates.add(trimmed)

        hevyToSeedAliases[lower]?.let { candidates.add(it) }
        SeedCatalog.legacyNameToHevyName[lower]?.let { candidates.add(it) }

        val parenMatch = Regex("""^(.+?)\s*\((Barbell|Dumbbell|Cable|Machine|Kettlebell|Band|Weighted)\)$""", RegexOption.IGNORE_CASE)
            .matchEntire(trimmed)
        if (parenMatch != null) {
            val base = parenMatch.groupValues[1].trim()
            val eq = parenMatch.groupValues[2].trim()
            candidates.add("$eq $base")
        }
        return candidates.toList()
    }

    internal fun inferExerciseType(title: String, sets: List<ParsedHevySet>): ExerciseType {
        val lower = title.lowercase(Locale.US)
        val hasDistance = sets.any { it.distanceKm != null }
        val hasWeight = sets.any { it.weightKg != null }
        val hasReps = sets.any { it.reps != null }
        val hasDuration = sets.any { it.durationSeconds != null }

        val isCardioDistanceTitle = lower in setOf(
            "treadmill", "running", "cycling", "walking", "swimming",
            "elliptical trainer", "rowing machine"
        )

        if ((hasDistance || isCardioDistanceTitle) && hasWeight && !hasDuration) {
            return ExerciseType.WEIGHT_AND_DISTANCE
        }
        if (hasDistance || isCardioDistanceTitle) {
            return ExerciseType.DISTANCE_AND_DURATION
        }
        if (hasDuration && !hasReps && hasWeight) {
            return ExerciseType.DURATION_AND_WEIGHT
        }
        if (hasDuration && !hasReps && !hasWeight) {
            return ExerciseType.DURATION
        }
        if (lower.contains("(assisted)") || lower.startsWith("assisted ")) {
            return ExerciseType.ASSISTED_BODYWEIGHT
        }
        if (hasWeight) {
            if (lower.startsWith("weighted ") && (lower.contains("pull") || lower.contains("chin") || lower.contains("dip"))) {
                return ExerciseType.WEIGHTED_BODYWEIGHT
            }
            return ExerciseType.WEIGHT_AND_REPS
        }
        if (hasReps) {
            return ExerciseType.BODYWEIGHT_REPS
        }
        return ExerciseType.WEIGHT_AND_REPS
    }

    internal fun inferCustomExerciseSpec(title: String, sets: List<ParsedHevySet>): InferredExerciseSpec {
        val lower = title.lowercase(Locale.US)
        val exerciseType = inferExerciseType(title, sets)

        val equipment = when {
            lower.contains("smith machine") || lower.contains("smith ") -> Equipment.MACHINE
            lower.contains("(barbell)") || lower.contains("barbell") || lower.contains("ez bar") -> Equipment.BARBELL
            lower.contains("(dumbbell)") || lower.contains("dumbbell") -> Equipment.DUMBBELL
            lower.contains("(kettlebell)") || lower.contains("kettlebell") -> Equipment.KETTLEBELL
            lower.contains("(cable)") || lower.contains("cable") || lower.contains("pulldown") ||
                lower.contains("pushdown") || lower.contains("pallof") || lower.contains("face pull") -> Equipment.CABLE_MACHINE
            lower.contains("(machine)") || lower.contains("machine") || lower.contains("treadmill") ||
                lower.contains("elliptical") || lower.contains("pec deck") || lower.contains("leg press") ||
                lower.contains("belt squat") -> Equipment.MACHINE
            lower.contains("band") -> Equipment.RESISTANCE_BAND
            lower.contains("plate") -> Equipment.PLATE
            exerciseType == ExerciseType.BODYWEIGHT_REPS || exerciseType == ExerciseType.DURATION -> Equipment.NONE
            else -> Equipment.OTHER
        }

        val (primary, secondary) = when {
            lower.contains("warm up") || lower.contains("stretching") ->
                MuscleGroup.FULL_BODY to emptyList()
            lower.contains("treadmill") || lower.contains("running") || lower.contains("cycling") ||
                lower.contains("walking") || lower.contains("swimming") || lower.contains("elliptical") ||
                lower.contains("rowing machine") || lower.contains("rope jump") || lower.contains("boxing") ->
                MuscleGroup.CARDIO to listOf(MuscleGroup.QUADRICEPS, MuscleGroup.CALVES)
            lower.contains("dead hang") ->
                MuscleGroup.FOREARMS to listOf(MuscleGroup.LATS, MuscleGroup.UPPER_BACK)
            lower.contains("abduction") ->
                MuscleGroup.ABDUCTORS to listOf(MuscleGroup.GLUTES)
            lower.contains("adduction") ->
                MuscleGroup.ADDUCTORS to listOf(MuscleGroup.QUADRICEPS)
            lower.contains("calf") || lower.contains("tibialis") || lower.contains("ankle") ->
                MuscleGroup.CALVES to emptyList()
            lower.contains("plank") || lower.contains("crunch") || lower.contains("pallof") ||
                lower.contains("leg raise") || lower.contains("sit-up") || lower.contains("sit up") ->
                MuscleGroup.ABDOMINALS to emptyList()
            lower.contains("hip thrust") || lower.contains("pull through") || lower.contains("hip external rotation") ->
                MuscleGroup.GLUTES to listOf(MuscleGroup.HAMSTRINGS)
            lower.contains("nordic") || lower.contains("leg curl") || lower.contains("romanian deadlift") ->
                MuscleGroup.HAMSTRINGS to listOf(MuscleGroup.GLUTES)
            lower.contains("deadlift") || lower.contains("good morning") || lower.contains("back extension") ||
                lower.contains("hyperextension") ->
                MuscleGroup.GLUTES to listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.LOWER_BACK)
            lower.contains("squat") || lower.contains("leg extension") || lower.contains("leg press") ||
                lower.contains("lunge") || lower.contains("hip flexion") ->
                MuscleGroup.QUADRICEPS to listOf(MuscleGroup.GLUTES)
            lower.contains("shrug") ->
                MuscleGroup.TRAPS to listOf(MuscleGroup.UPPER_BACK)
            lower.contains("reverse fly") || lower.contains("face pull") ->
                MuscleGroup.SHOULDERS to listOf(MuscleGroup.UPPER_BACK)
            lower.contains("lateral raise") || lower.contains("front raise") ||
                lower.contains("shoulder press") || lower.contains("overhead press") ->
                MuscleGroup.SHOULDERS to listOf(MuscleGroup.TRICEPS)
            lower.contains("tricep") || lower.contains("pushdown") || lower.contains("skullcrusher") ||
                lower.contains("kickback") ->
                MuscleGroup.TRICEPS to emptyList()
            lower.contains("bicep") || lower.contains("curl") ->
                MuscleGroup.BICEPS to listOf(MuscleGroup.FOREARMS)
            lower.contains("pull up") || lower.contains("pull-up") || lower.contains("chin up") ||
                lower.contains("chin-up") || lower.contains("pulldown") || lower.contains("pull in") ->
                MuscleGroup.LATS to listOf(MuscleGroup.BICEPS, MuscleGroup.UPPER_BACK)
            lower.contains("row") ->
                MuscleGroup.UPPER_BACK to listOf(MuscleGroup.LATS, MuscleGroup.BICEPS)
            lower.contains("bench") || lower.contains("chest") || lower.contains("ches press") ||
                lower.contains("cable press") || lower.contains("crossover") || lower.contains("butterfly") ||
                lower.contains("pec deck") || lower.contains("push up") || lower.contains("push-up") ||
                lower.contains("dip") ->
                MuscleGroup.CHEST to listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS)
            else ->
                MuscleGroup.OTHER to emptyList()
        }

        return InferredExerciseSpec(
            name = title.trim(),
            equipment = equipment,
            primaryMuscle = primary,
            secondaryMuscles = secondary,
            exerciseType = exerciseType
        )
    }
}
