package com.carbonlift.app.data.repository

import android.net.Uri
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream

// Only user-picked media lives in files/media. Catalog GIFs ship with the APK.
private fun BackupPayload.mapMedia(resolve: (String) -> String?) = copy(
    preferences = preferences?.copy(profilePhotoUri = preferences.profilePhotoUri?.let(resolve)),
    customExercises = customExercises.map { it.copy(imageUri = it.imageUri?.let(resolve)) },
    measurements = measurements.map { it.copy(progressPhotoUri = it.progressPhotoUri?.let(resolve)) },
    workouts = workouts.map { it.copy(mediaUris = it.mediaUris.mapNotNull(resolve)) }
)

private val mediaName = Regex("""media/[A-Za-z0-9_-]{1,160}\.(gif|mp4|png|jpg|jpeg)""")
private const val MANIFEST = "backup.json"

@OptIn(ExperimentalSerializationApi::class)
internal class BackupArchive(private val directory: File) {
    private val json = Json { ignoreUnknownKeys = true }

    // Never open a path supplied by a backup outside the app's media directory.
    private fun localFile(uri: String): File? {
        val parsed = Uri.parse(uri)
        if (parsed.scheme != "file") return null
        val file = File(parsed.path ?: return null).canonicalFile
        return file.takeIf { it.parentFile == directory.canonicalFile && it.isFile }
    }

    fun write(payload: BackupPayload, output: OutputStream): Boolean {
        val files = linkedMapOf<String, File>()
        var missing = false
        val manifest = payload.mapMedia { uri ->
            val file = localFile(uri)
            if (file == null) {
                missing = true
                null
            } else {
                val name = "media/${file.name}"
                require(mediaName.matches(name))
                files[name] = file
                name
            }
        }
        ZipOutputStream(output.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(MANIFEST))
            json.encodeToStream(manifest, zip)
            zip.closeEntry()
            zip.setLevel(0) // Photos and videos are already compressed.
            for ((name, file) in files) {
                zip.putNextEntry(ZipEntry(name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        return missing
    }

    // Old JSON backups carried local paths only. Reuse files still on this device.
    fun legacy(text: String): BackupPayload {
        val payload = json.decodeFromString<BackupPayload>(text)
        if (payload.version != 1 || (payload.folders.isEmpty() && payload.customExercises.isEmpty() &&
                payload.routines.isEmpty() && payload.workouts.isEmpty() && payload.measurements.isEmpty() &&
                payload.perSideBuiltIns.isEmpty())) {
            throw SerializationException("Invalid legacy backup")
        }
        return payload.mapMedia { uri -> uri.takeIf { localFile(it) != null } }
    }

    suspend fun read(input: InputStream, restore: suspend (BackupPayload) -> Unit): BackupPayload {
        val created = mutableListOf<File>()
        var committed = false
        try {
            val payload = ZipInputStream(input).use { zip -> unpack(zip, created) }
            // Navigating away during the database commit must not remove referenced files.
            withContext(NonCancellable) {
                restore(payload)
                committed = true
            }
            return payload
        } finally {
            if (!committed) created.forEach { it.delete() }
        }
    }

    private fun unpack(zip: ZipInputStream, created: MutableList<File>): BackupPayload {
        if (zip.nextEntry?.name != MANIFEST) throw SerializationException("Missing manifest")
        val manifest = json.decodeFromStream<BackupPayload>(zip)
        if (manifest.version != 2 || manifest.preferences == null) {
            throw SerializationException("Invalid backup manifest")
        }
        zip.closeEntry()

        val remaining = mutableSetOf<String>()
        manifest.mapMedia { name ->
            if (!mediaName.matches(name)) throw SerializationException("Invalid media reference")
            remaining.add(name)
            name
        }
        val restored = mutableMapOf<String, String>()
        if (remaining.isNotEmpty()) directory.mkdirs()
        while (true) {
            val entry = zip.nextEntry ?: break
            if (!remaining.remove(entry.name)) throw SerializationException("Unexpected file")
            val file = unpackMedia(zip, entry.name.substringAfter('/'), created)
            restored[entry.name] = Uri.fromFile(file).toString()
        }
        if (remaining.isNotEmpty()) throw SerializationException("Missing attachment")
        return manifest.mapMedia { restored.getValue(it) }
    }

    private fun unpackMedia(zip: ZipInputStream, name: String, created: MutableList<File>): File {
        val temporary = File.createTempFile("restore", ".tmp", directory)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            // Reserve room for the database and bound extraction even for compressed entries.
            var budget = directory.usableSpace - 64L * 1024 * 1024
            temporary.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val n = zip.read(buffer)
                    if (n < 0) break
                    budget -= n
                    if (budget < 0) throw IOException("Insufficient storage")
                    digest.update(buffer, 0, n)
                    output.write(buffer, 0, n)
                }
            }
            zip.closeEntry()
            val hash = digest.digest()
            var file = File(directory, name)
            if (file.exists() && !file.hasDigest(hash)) {
                val hex = hash.joinToString("") { "%02x".format(it) }
                file = File(directory, "restored_$hex.${file.extension}")
                if (file.exists() && !file.hasDigest(hash)) throw IOException("Media conflict")
            }
            if (!file.exists()) {
                if (!temporary.renameTo(file)) throw IOException("Cannot restore media")
                created.add(file)
            }
            return file
        } finally {
            temporary.delete()
        }
    }

    private fun File.hasDigest(expected: ByteArray): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
        DigestInputStream(inputStream(), digest).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (input.read(buffer) != -1) Unit
        }
        return digest.digest().contentEquals(expected)
    }
}
