package com.viewfinder.common

import org.springframework.http.HttpStatus

class AppException(
    val code: ErrorCode,
) : RuntimeException(code.name)

enum class ErrorCode(
    val status: HttpStatus,
    val message: String,
) {
    LOGIN_REQUIRED(HttpStatus.UNAUTHORIZED, "다시 로그인해 주세요"),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "잠시 후 다시 시도해 주세요"),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "잠시 후 다시 시도해 주세요"),
}
