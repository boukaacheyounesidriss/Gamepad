package com.example.bridge

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tiny bounded diagnostic logger for low-RAM Android 14 TV devices.
 * Writes rolling lines to internal storage (max ~8 KB) and Logcat without spawning threads.
 */
object ServiceDiagnostics {
  private const val TAG = "PadBridgeService"
  private const val LOG_FILE_NAME = "padbridge_service.log"
  private const val MAX_FILE_BYTES = 8 * 1024L
  private const val MAX_READ_LINES = 20

  fun log(context: Context?, message: String, error: Throwable? = null) {
    if (error != null) {
      Log.e(TAG, message, error)
    } else {
      Log.i(TAG, message)
    }
    if (context == null) return
    runCatching {
      val file = File(context.applicationContext.filesDir, LOG_FILE_NAME)
      if (file.exists() && file.length() > MAX_FILE_BYTES) {
        val kept = file.readLines().takeLast(12).joinToString("\n", postfix = "\n")
        file.writeText(kept)
      }
      val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
      val detail = if (error != null) " [${error.javaClass.simpleName}: ${error.message}]" else ""
      file.appendText("$ts  $message$detail\n")
    }
  }

  fun readRecent(context: Context): List<String> =
    runCatching {
      val file = File(context.applicationContext.filesDir, LOG_FILE_NAME)
      if (!file.exists()) return emptyList()
      file.readLines().filter { it.isNotBlank() }.takeLast(MAX_READ_LINES).reversed()
    }.getOrDefault(emptyList())

  fun clear(context: Context) {
    runCatching {
      val file = File(context.applicationContext.filesDir, LOG_FILE_NAME)
      if (file.exists()) file.writeText("")
    }
  }
}
