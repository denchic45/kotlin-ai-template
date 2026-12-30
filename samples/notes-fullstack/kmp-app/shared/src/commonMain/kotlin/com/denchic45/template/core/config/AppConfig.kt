package com.denchic45.template.core.config

/**
 * Конфигурация приложения и окружения.
 * Для разных окружений (dev / staging / prod) передавайте нужный экземпляр через DI.
 */
data class AppConfig(
    val apiBaseUrl: String = DEFAULT_API_BASE_URL
) {
    companion object {
        const val DEFAULT_API_BASE_URL = "http://10.0.2.2:8080"
    }
}
