package com.denchic45.template.backend.user

import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.profile.model.UserResponse
import com.denchic45.template.backend.core.util.routeEither
import com.denchic45.template.backend.plugins.userId
import io.ktor.http.*
import io.ktor.openapi.jsonSchema
import io.ktor.server.auth.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.describe
import io.ktor.utils.io.*
import org.koin.ktor.ext.inject

@OptIn(ExperimentalKtorApi::class)
fun Route.userRoutes() {
    val userService by inject<UserService>()

    authenticate {
        route("/user") {
            get {
                routeEither {
                    userService.find(userId)
                }
            }.describe {
                summary = "Получение профиля текущего пользователя"
                description = "Возвращает информацию о текущем авторизованном пользователе на основе JWT токена."
                tag("User")
                security {
                    requirement("bearerAuth")
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Профиль пользователя успешно получен"
                        schema = jsonSchema<UserResponse>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Пользователь не авторизован или токен недействителен"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Пользователь не найден"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }
        }
    }
}
