package com.carbonlift.app.ui.screens.exercise

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.germanExerciseNames
import com.carbonlift.app.data.model.localizedName
import java.util.Locale

private val SEARCH_SYNONYMS = mapOf(
    "db" to "dumbbell",
    "bb" to "barbell",
    "ez" to "ez bar",
    "ohp" to "overhead press",
    "rdl" to "romanian deadlift",
    "sldl" to "stiff legged deadlift",
    "bi" to "biceps",
    "bis" to "biceps",
    "tri" to "triceps",
    "tris" to "triceps",
    "abs" to "abdominals",
    "quad" to "quadriceps",
    "quads" to "quadriceps",
    "ham" to "hamstrings",
    "hams" to "hamstrings",
    "delt" to "shoulders",
    "delts" to "shoulders",
    "pec" to "chest",
    "pecs" to "chest",
    "cable" to "cable machine",
    "pulldown" to "lat pulldown",
    "calf" to "calves",
    "trap" to "traps"
)

private val separators = Regex("[^\\p{L}\\p{N}]+")
private val formerReverseLabel = Regex("umgekehrt(e[rmns]?)?")

private fun normalizeSearchText(value: String): String = value.lowercase(Locale.ROOT)
    .replace('ä', 'a').replace('ö', 'o').replace('ü', 'u').replace("ß", "ss")
    .replace(separators, " ").trim()

/** Keep the original token as an option, including for user-defined exercise names. */
internal class ExerciseQuery(raw: String) {
    val text = normalizeSearchText(raw)
    val terms = text.split(' ').filter(String::isNotEmpty).map { token ->
        buildSet {
            add(token)
            SEARCH_SYNONYMS[token]?.let { add(it) }
            if (formerReverseLabel.matches(token)) add("reverse")
            add(token.replace("ae", "a").replace("oe", "o").replace("ue", "u"))
        }
    }

    fun matches(text: String): Boolean = terms.all { alternatives ->
        alternatives.any { text.contains(it) }
    }
}

@Composable
internal fun rememberSearchLabels(): SearchLabels {
    val context = LocalContext.current
    return remember(context) {
        val languages = listOf(Locale.ENGLISH, Locale.GERMAN).map { locale ->
            val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
            context.createConfigurationContext(config).resources
        }
        SearchLabels { id -> languages.joinToString(" ") { it.getString(id) } }
    }
}

internal class SearchLabels(labels: (Int) -> String) {
    val muscles = MuscleGroup.entries.associateWith { muscle ->
        val category = muscle.radarCategory?.let { labels(it.displayNameRes) }.orEmpty()
        normalizeSearchText(labels(muscle.displayNameRes) + " " + category)
    }
    val equipment = Equipment.entries.associateWith { normalizeSearchText(labels(it.displayNameRes)) }

    fun matchesMuscle(muscle: MuscleGroup, query: ExerciseQuery): Boolean =
        query.matches(muscles.getValue(muscle))
}

/** Build once per catalog update. Keep both names searchable regardless of the display language. */
internal class ExerciseSearchEntry(
    val exercise: Exercise,
    labels: SearchLabels,
    displayName: String = exercise.localizedName
) {
    private val visibleName = normalizeSearchText(displayName)
    private val names = listOfNotNull(
        exercise.name,
        if (exercise.isCustom) null else germanExerciseNames[exercise.name]
    ).map(::normalizeSearchText).distinct()
    private val primary = labels.muscles.getValue(exercise.primaryMuscle)
    private val equipment = labels.equipment.getValue(exercise.equipment)
    private val searchable = buildString {
        names.forEach { append(it).append(' ') }
        append(primary).append(' ').append(equipment)
        exercise.secondaryMuscles.forEach { append(' ').append(labels.muscles.getValue(it)) }
    }

    fun score(query: ExerciseQuery): Int {
        if (query.text.isEmpty()) return 1
        if (!query.matches(searchable)) return 0
        // At the same match quality, prefer words the user can see in the results.
        val nameScore = names.maxOf { name ->
            when {
                name == query.text -> 1000
                name.startsWith(query.text) -> 500
                name.contains(" " + query.text) -> 300
                query.matches(name) -> if (query.terms.size > 1) 140 else 20
                else -> 0
            }
        }
        var score = 10 + nameScore
        if (visibleName.startsWith(query.text) || visibleName.contains(" " + query.text)) score += 40
        for (term in query.terms) {
            if (term.any { primary.contains(it) }) score += 60
            if (term.any { equipment.contains(it) }) score += 15
        }
        if (exercise.lastUsedAt > 0L) score += 25
        if (exercise.isCustom) score += 10
        return score
    }
}
