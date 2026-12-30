package com.flick.flickwave.debug

import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Process
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

/**
 * Debug-only uncaught exception handler that captures the full stack trace, saves it to
 * filesDir/last_crash.txt, and launches [DebugCrashActivity] in a clean task so testers can
 * copy/inspect the exact error instead of watching the app close silently.
 */
object CrashReporter {
    const val EXTRA_STACK_TRACE = "extra_stack_trace"
    const val EXTRA_THREAD_NAME = "extra_thread_name"

    fun install(app: Application) {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val report = buildString {
                appendLine("FlickWave Debug Crash Report")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                appendLine("Thread: ${thread.name}")
                appendLine("Exception: ${throwable::class.java.name}: ${throwable.message}")
                appendLine("----------------------------------------")
                append(sw.toString())
            }

            runCatching {
                File(app.filesDir, "last_crash.txt").writeText(report)
            }

            val launched = runCatching {
                val intent = Intent(app, DebugCrashActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
                    )
                    putExtra(EXTRA_STACK_TRACE, report.take(24_000))
                    putExtra(EXTRA_THREAD_NAME, thread.name)
                }
                app.startActivity(intent)
                true
            }.getOrDefault(false)

            if (launched) {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            } else {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
