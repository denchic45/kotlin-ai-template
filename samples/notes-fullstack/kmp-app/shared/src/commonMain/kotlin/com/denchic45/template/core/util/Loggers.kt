package com.denchic45.template.core.util

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.platformLogWriter

fun initLogging(isDebug: Boolean) {
    Logger.setLogWriters(platformLogWriter())
    Logger.setMinSeverity(if (isDebug) Severity.Verbose else Severity.Warn)
}

inline fun <reified T : Any> T.createLogger(parentLogger: Logger? = null): Logger {
    val className = T::class.simpleName ?: "Unknown"

    return if (parentLogger != null && parentLogger.tag.isNotEmpty()) {
        val compositeTag = "${parentLogger.tag}:$className"
        parentLogger.withTag(compositeTag)
    } else {
        Logger.withTag(className)
    }
}

val AuthLogger = Logger.withTag("auth")
val NoteLogger = Logger.withTag("note")
val KtorLogger = Logger.withTag("ktor")
val SyncLogger = Logger.withTag("sync")
val NavLogger = Logger.withTag("nav")
val ErrorLogger = Logger.withTag("error")