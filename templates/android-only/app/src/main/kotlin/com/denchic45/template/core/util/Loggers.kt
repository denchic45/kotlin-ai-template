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
        parentLogger.withTag("${parentLogger.tag}:$className")
    } else {
        Logger.withTag(className)
    }
}

val NavLogger = Logger.withTag("nav")
val ErrorLogger = Logger.withTag("error")
