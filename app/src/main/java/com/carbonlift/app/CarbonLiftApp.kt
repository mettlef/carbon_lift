package com.carbonlift.app

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.carbonlift.app.data.local.CarbonLiftDatabase
import com.carbonlift.app.data.local.PreferencesRepository
import com.carbonlift.app.data.repository.WorkoutRepository
import com.carbonlift.app.widget.CalendarWidgetUpdater
import java.io.File
import java.util.UUID

class CarbonLiftApp : Application(), ImageLoaderFactory {
    lateinit var database: CarbonLiftDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var workoutRepository: WorkoutRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = CarbonLiftDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        workoutRepository = WorkoutRepository(
            resources = resources,
            db = database,
            onWorkoutsChanged = { CalendarWidgetUpdater.refreshAll(this) }
        )
        CalendarWidgetUpdater.refreshAll(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(false)
            .build()
    }
}

object MediaStorageHelper {
    fun persistPickedMedia(context: Context, sourceUri: Uri, prefix: String = "media"): String? {
        return runCatching {
            val mime = context.contentResolver.getType(sourceUri) ?: ""
            val ext = when {
                mime.contains("gif") -> "gif"
                mime.contains("video") || mime.contains("mp4") -> "mp4"
                mime.contains("png") -> "png"
                else -> "jpg"
            }
            val dir = File(context.filesDir, "media").apply { mkdirs() }
            val dest = File(dir, "${prefix}_${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(dest).toString()
        }.getOrNull()
    }
}
