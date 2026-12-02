package com.example.data.local

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "DurableBackup"
private const val MIRROR_FILE_NAME = "shiori_durable_mirror.json"
private const val MIRROR_PREFS_NAME = "shiori_durable_mirror_prefs"
private const val KEY_MIRROR_JSON = "mirror_json"
private const val KEY_LAST_SAVED = "last_saved_epoch_ms"

class DurableBackupManager(context: Context) {

  private val appContext = context.applicationContext
  private val prefs = appContext.getSharedPreferences(MIRROR_PREFS_NAME, Context.MODE_PRIVATE)
  private val mirrorFile = File(appContext.filesDir, MIRROR_FILE_NAME)
  private val tempMirrorFile = File(appContext.filesDir, "$MIRROR_FILE_NAME.tmp")

  suspend fun writeMirrorSnapshot(snapshot: ShioriBackupSnapshot): Long = withContext(Dispatchers.IO) {
    val json = BackupJsonCodec.encode(snapshot)
    try {
      tempMirrorFile.writeText(json, Charsets.UTF_8)
      if (!tempMirrorFile.renameTo(mirrorFile)) {
        mirrorFile.writeText(json, Charsets.UTF_8)
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed writing mirror file", e)
    }

    try {
      prefs.edit()
        .putString(KEY_MIRROR_JSON, json)
        .putLong(KEY_LAST_SAVED, snapshot.exportedAtEpochMs)
        .commit()
    } catch (e: Exception) {
      Log.e(TAG, "Failed writing SharedPreferences mirror", e)
    }
    snapshot.exportedAtEpochMs
  }

  suspend fun readMirrorSnapshot(): ShioriBackupSnapshot? = withContext(Dispatchers.IO) {
    val fileText = runCatching {
      if (mirrorFile.exists()) mirrorFile.readText(Charsets.UTF_8) else null
    }.getOrNull()

    val raw = fileText?.takeIf { it.isNotBlank() }
      ?: prefs.getString(KEY_MIRROR_JSON, null)?.takeIf { it.isNotBlank() }
      ?: return@withContext null

    return@withContext runCatching { BackupJsonCodec.decode(raw) }
      .onFailure { Log.e(TAG, "Failed decoding mirror snapshot", it) }
      .getOrNull()
  }

  fun hasMirrorSnapshot(): Boolean =
    mirrorFile.exists() || !prefs.getString(KEY_MIRROR_JSON, null).isNullOrBlank()

  fun getLastMirrorSavedAtMs(): Long = prefs.getLong(KEY_LAST_SAVED, 0L)

  suspend fun exportJsonToUri(uri: Uri, snapshot: ShioriBackupSnapshot): Result<Long> =
    withContext(Dispatchers.IO) {
      runCatching {
        val json = BackupJsonCodec.encode(snapshot)
        appContext.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(json.toByteArray(Charsets.UTF_8))
          out.flush()
        } ?: error("Unable to open destination file for writing.")
        snapshot.exportedAtEpochMs
      }
    }

  suspend fun importJsonFromUri(uri: Uri): Result<ShioriBackupSnapshot> =
    withContext(Dispatchers.IO) {
      runCatching {
        val raw = appContext.contentResolver.openInputStream(uri)?.use { input ->
          input.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Unable to read selected backup file.")
        BackupJsonCodec.decode(raw)
      }
    }
}
