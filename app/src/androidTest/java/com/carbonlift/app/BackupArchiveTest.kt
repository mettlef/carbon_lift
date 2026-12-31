package com.carbonlift.app

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.carbonlift.app.data.model.BodyMeasurement
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WeightUnit
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.repository.BackupArchive
import com.carbonlift.app.data.repository.BackupPayload
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.DayOfWeek
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackupArchiveTest {
    @get:Rule val temp = TemporaryFolder(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir)

    @Test
    fun portableSettingsAndMediaSurviveFileNameCollisionAndRepeatedRestore() = runBlocking {
        val source = temp.newFolder("source")
        val photo = File(source, "profile.jpg").apply { writeText("original") }
        val uri = Uri.fromFile(photo).toString()
        val video = File(source, "workout.mp4").apply { writeBytes(ByteArray(200000) { it.toByte() }) }
        val settings = UserPreferences(
            profileName = "Müller", profilePhotoUri = uri, weightUnit = WeightUnit.LBS,
            firstDayOfWeek = DayOfWeek.SUNDAY, defaultRestTimerSeconds = 135, rpeTrackingEnabled = true,
            soundsMuted = true
        )
        val backup = BackupPayload(
            version = 2, preferences = settings,
            measurements = listOf(BodyMeasurement(recordedAtMillis = 1, progressPhotoUri = uri)),
            workouts = listOf(WorkoutWithExercises(
                name = "Run", startedAtMillis = 1, endedAtMillis = 1001, durationSeconds = 1,
                mediaUris = listOf(Uri.fromFile(video).toString())
            ))
        )
        val bytes = ByteArrayOutputStream()
        assertFalse(BackupArchive(source).write(backup, bytes))
        val target = temp.newFolder("destination")
        val existing = File(target, photo.name).apply { writeText("local") }
        repeat(2) {
            BackupArchive(target).read(bytes.toByteArray().inputStream()) { restored ->
                val newUri = restored.measurements.single().progressPhotoUri!!
                assertEquals(settings.copy(profilePhotoUri = newUri), restored.preferences)
                assertEquals("original", File(Uri.parse(newUri).path!!).readText())
                val videoUri = restored.workouts.single().mediaUris.single()
                assertArrayEquals(video.readBytes(), File(Uri.parse(videoUri).path!!).readBytes())
            }
            assertEquals("local", existing.readText())
            assertEquals(3, target.listFiles()!!.size)
        }
    }

    @Test
    fun missingAttachmentRejectsRestoreAndCleansUpOnlyNewFiles() = runBlocking {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry("backup.json"))
            zip.write("""{"version":2,"preferences":{"profilePhotoUri":"media/a.jpg"},
                "measurements":[{"recordedAtMillis":1,"progressPhotoUri":"media/b.jpg"}]}""".toByteArray())
            zip.putNextEntry(ZipEntry("media/a.jpg"))
            zip.write("photo".toByteArray())
        }
        val target = temp.newFolder("destination")
        val existing = File(target, "untouched.jpg").apply { writeText("local") }
        try {
            BackupArchive(target).read(bytes.toByteArray().inputStream()) { fail("Applied incomplete backup") }
            fail("Accepted incomplete backup")
        } catch (_: IllegalArgumentException) {
            assertEquals(listOf(existing), target.listFiles()!!.toList())
        }
    }
}
