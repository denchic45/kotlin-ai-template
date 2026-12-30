package com.denchic45.template.backend.auth

import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.profile.model.LoginRequest
import com.denchic45.template.api.profile.model.RefreshTokenRequest
import com.denchic45.template.api.profile.model.RegisterRequest
import com.denchic45.template.api.profile.model.TokensResponse
import com.denchic45.template.backend.core.util.routeEither
import io.ktor.http.*
import io.ktor.openapi.jsonSchema
import io.ktor.server.request.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.describe
import io.ktor.utils.io.*
import org.koin.ktor.ext.inject

@OptIn(ExperimentalKtorApi::class)
fun Route.authRoutes() {
    val authService by inject<AuthService>()

    route("/auth") {
        post("/register") {
            val request = call.receive<RegisterRequest>()
            routeEither {
                authService.register(request)
            }
        }.describe {
            summary = "Регистрация нового пользователя"
            description = "Создает новую учетную запись пользователя и возвращает пару JWT-токенов."
            tag("Auth")
            requestBody {
                description = "Данные для регистрации"
                required = true
                schema = jsonSchema<RegisterRequest>()
            }
            responses {
                HttpStatusCode.OK {
                    description = "Успешная регистрация"
                    schema = jsonSchema<TokensResponse>()
                }
                HttpStatusCode.BadRequest {
                    description = "Ошибка валидации параметров регистрации"
                    schema = jsonSchema<ApiError>()
                }
            }
        }

        post("/login") {
            val request = call.receive<LoginRequest>()
            routeEither {
                authService.login(request)
            }
        }.describe {
            summary = "Вход пользователя в систему"
            description = "Аутентифицирует пользователя по email/паролю и возвращает пару JWT-токенов."
            tag("Auth")
            requestBody {
                description = "Учетные данные пользователя"
                required = true
                schema = jsonSchema<LoginRequest>()
            }
            responses {
                HttpStatusCode.OK {
                    description = "Успешная аутентификация"
                    schema = jsonSchema<TokensResponse>()
                }
                HttpStatusCode.BadRequest {
                    description = "Неверный формат запроса"
                    schema = jsonSchema<ApiError>()
                }
                HttpStatusCode.Unauthorized {
                    description = "Неверный логин или пароль"
                    schema = jsonSchema<ApiError>()
                }
            }
        }

        post("/refresh") {
            val request = call.receive<RefreshTokenRequest>()
            routeEither {
                authService.rotateTokens(request.refreshToken)
            }
        }.describe {
            summary = "Обновление пары токенов"
            description = "Генерирует новую пару access/refresh токенов по действующему refresh-токену."
            tag("Auth")
            requestBody {
                description = "Действующий refresh-токен"
                required = true
                schema = jsonSchema<RefreshTokenRequest>()
            }
            responses {
                HttpStatusCode.OK {
                    description = "Новая пара токенов успешно выдана"
                    schema = jsonSchema<TokensResponse>()
                }
                HttpStatusCode.BadRequest {
                    description = "Отсутствует refresh токен"
                    schema = jsonSchema<ApiError>()
                }
                HttpStatusCode.Unauthorized {
                    description = "Недействительный или просроченный refresh токен"
                    schema = jsonSchema<ApiError>()
                }
            }
        }
    }
}
