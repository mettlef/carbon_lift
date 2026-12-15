package com.carbonlift.app

import com.carbonlift.app.data.local.SeedCatalog
import com.carbonlift.app.data.model.MuscleGroup
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SeedCatalogIntegrityTest {

    @Test
    fun cableLatPulldownUsesSeatedBarDemoAndKeepsStandingVariantSeparate() {
        val exercises = SeedCatalog.defaultExercises.associateBy { it.name }
        assertEquals("file:///android_asset/gifs/0150-eYnzaCm.gif", exercises.getValue("Lat Pulldown (Cable)").imageUri)
        assertEquals("file:///android_asset/gifs/2330-LEprlgG.gif", exercises.getValue("Cable Standing Cross-Over Pulldown").imageUri)
    }

    @Test
    fun seedCatalogHasUniqueNamesValidMusclesAndMatchingGifAssets() {
        val exercises = SeedCatalog.defaultExercises
        assertTrue("Expected built-in CarbonLift catalog to be populated", exercises.isNotEmpty())

        val seenNames = mutableSetOf<String>()
        val referencedGifs = mutableSetOf<String>()

        val assetsDir = sequenceOf(
            File("src/main/assets/gifs"),
            File("app/src/main/assets/gifs")
        ).firstOrNull { it.isDirectory }
            ?: error("Could not locate assets/gifs directory from ${File(".").absolutePath}")

        val diskGifs = assetsDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("gif", ignoreCase = true) }
            ?.map { it.name }
            ?.toSet()
            ?: emptySet()

        assertTrue("Expected GIF assets on disk", diskGifs.isNotEmpty())

        for (ex in exercises) {
            assertFalse("Blank exercise name", ex.name.isBlank())
            assertFalse("Built-in exercise cannot be marked custom: ${ex.name}", ex.isCustom)
            assertTrue("Duplicate exercise name: ${ex.name}", seenNames.add(ex.name.lowercase()))

            val secondary = Json.decodeFromString<List<MuscleGroup>>(ex.secondaryMusclesJson)
            assertFalse(
                "Primary muscle should not repeat in secondary muscles for ${ex.name}",
                ex.primaryMuscle in secondary
            )

            val uri = ex.imageUri
            if (uri != null) {
                val prefix = "file:///android_asset/gifs/"
                assertTrue("Unexpected imageUri format on ${ex.name}: $uri", uri.startsWith(prefix))
                val fileName = uri.removePrefix(prefix)
                val file = File(assetsDir, fileName)
                assertTrue("Missing GIF asset $fileName for ${ex.name}", file.isFile && file.length() > 0L)
                referencedGifs.add(fileName)
            }
        }

        assertEquals(
            "Every GIF file in assets/gifs should be used by SeedCatalog",
            diskGifs,
            referencedGifs
        )
    }
}
