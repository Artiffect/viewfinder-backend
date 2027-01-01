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
    IMAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "사진을 찾을 수 없어요. 다시 올려 주세요"),
    SHOT_NOT_FOUND(HttpStatus.NOT_FOUND, "지워졌거나 볼 수 없는 기록이에요"),
    SHOT_DAILY_LIMIT(HttpStatus.TOO_MANY_REQUESTS, "기록은 하루에 20개까지 남길 수 있어요. 내일 다시 올려 주세요"),
    SHOT_TEXT_TOO_LONG(HttpStatus.BAD_REQUEST, "글은 1,000자, 보정 메모는 500자, 기종·렌즈·보정 앱은 100자까지 적을 수 있어요"),
    SHOT_TEXT_INVALID(HttpStatus.BAD_REQUEST, "저장할 수 없는 글자가 있어요. 지우고 다시 적어 주세요"),
    SHOT_VALUE_OUT_OF_RANGE(HttpStatus.BAD_REQUEST, "촬영값이나 보정값에 넣을 수 없는 숫자나 날짜가 있어요"),
    SHOT_LOCATION_INVALID(HttpStatus.BAD_REQUEST, "위치가 올바르지 않아요. 지도에서 다시 골라 주세요"),
    SHOT_EDIT_APP_REQUIRED(HttpStatus.BAD_REQUEST, "보정값을 적으려면 보정 앱을 골라 주세요"),
    SHOT_UNEDITED_WITH_EDIT(HttpStatus.BAD_REQUEST, "무보정을 고르면 보정값을 적을 수 없어요"),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "잠시 후 다시 시도해 주세요"),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "잠시 후 다시 시도해 주세요"),
}
