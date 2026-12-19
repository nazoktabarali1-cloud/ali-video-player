package com.videoplayer.pro.data

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashRecoveryHandler {
    private const val CRASH_FILE_NAME = "last_crash_report.txt"
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val report = buildString {
                    appendLine("Time: $timestamp")
                    appendLine("Thread: ${thread.name}")
                    appendLine("Error: ${throwable.javaClass.simpleName}: ${throwable.message ?: "N/A"}")
                    appendLine()
                    append(sw.toString().take(2500))
                }
                File(appContext.filesDir, CRASH_FILE_NAME).writeText(report, Charsets.UTF_8)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun getLastCrashReport(context: Context): String? {
        val file = File(context.filesDir, CRASH_FILE_NAME)
        if (!file.exists()) return null
        return runCatching { file.readText(Charsets.UTF_8).takeIf { it.isNotBlank() } }.getOrNull()
    }

    fun clearLastCrashReport(context: Context) {
        runCatching { File(context.filesDir, CRASH_FILE_NAME).delete() }
    }
}
