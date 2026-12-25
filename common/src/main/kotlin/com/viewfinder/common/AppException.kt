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
    IMAGE_NOT_JPEG(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "JPEG 사진만 올릴 수 있어요. 보정 앱에서 JPEG로 내보내 주세요"),
    IMAGE_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "사진이 너무 커요. 50MB, 5,000만 화소 이하로 줄여서 올려 주세요"),
    IMAGE_DAILY_LIMIT(HttpStatus.TOO_MANY_REQUESTS, "하루에 올릴 수 있는 사진을 모두 올렸어요. 내일 다시 올려 주세요"),
    IMAGE_STORAGE_FULL(HttpStatus.SERVICE_UNAVAILABLE, "지금은 사진을 더 올릴 수 없어요"),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "잠시 후 다시 시도해 주세요"),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "잠시 후 다시 시도해 주세요"),
}
