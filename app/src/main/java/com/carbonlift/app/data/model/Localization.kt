package com.carbonlift.app.data.model

import java.util.Locale

/** Accept keyboard input and the localized digits emitted by UnitFormatter. */
fun String.toInputDoubleOrNull(): Double? = buildString(length) {
    for (char in this@toInputDoubleOrNull) {
        append(when (char) {
            ',', '\u066B' -> '.'
            else -> char.digitToIntOrNull()?.digitToChar() ?: char
        })
    }
}.toDoubleOrNull()

val Exercise.localizedName: String
    get() = if (!isCustom && Locale.getDefault().language == "de") {
        germanExerciseNames[name] ?: name
    } else name
