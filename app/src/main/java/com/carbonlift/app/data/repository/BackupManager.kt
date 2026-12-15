package com.carbonlift.app.data.repository

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import com.carbonlift.app.R
import com.carbonlift.app.data.local.PreferencesRepository
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class BackupManager(
    private val context: Context,
    private val workouts: WorkoutRepository,
    private val preferences: PreferencesRepository
) {
    private val archive = BackupArchive(File(context.filesDir, "media"))
    private val lock = Mutex()

    suspend fun export(output: OutputStream): String = lock.withLock {
        val locales = if (Build.VERSION.SDK_INT >= 33) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales?.toLanguageTags()
        } else null
        val payload = workouts.snapshot().copy(
            version = 2,
            preferences = preferences.preferencesFlow.first(),
            languageTags = locales
        )
        val missing = archive.write(payload, output)
        context.getString(if (missing) R.string.backup_missing_media else R.string.backup_exported_successfully)
    }

    suspend fun importData(input: InputStream): String = lock.withLock {
        val stream = input.buffered()
        stream.mark(4)
        val isZip = stream.read() == 'P'.code && stream.read() == 'K'.code
        stream.reset()
        if (!isZip) {
            val text = stream.bufferedReader().readText().trimStart('\uFEFF').trim()
            if (HevyCsvImporter.looksLikeCsv(text)) return@withLock workouts.importCsv(text)
            require(text.startsWith("{")) { context.getString(R.string.unsupported_import_file) }
            workouts.restoreBackup(archive.legacy(text))
            return@withLock context.getString(R.string.legacy_backup_imported)
        }

        val payload = archive.read(stream) { workouts.restoreBackup(it) }
        withContext(NonCancellable) {
            preferences.restore(requireNotNull(payload.preferences))
            if (Build.VERSION.SDK_INT >= 33 && payload.languageTags != null) {
                context.getSystemService(LocaleManager::class.java)?.applicationLocales =
                    LocaleList.forLanguageTags(payload.languageTags)
            }
        }
        context.getString(R.string.backup_imported_successfully)
    }
}
