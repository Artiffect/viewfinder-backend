package com.viewfinder.shot.domain

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode

internal fun checkText(
    text: String?,
    max: Int,
) {
    if (text == null) return
    if (text.length > max) throw AppException(ErrorCode.SHOT_TEXT_TOO_LONG)
    if ('\u0000' in text) throw AppException(ErrorCode.SHOT_TEXT_INVALID) // PostgreSQL이 저장하지 못하는 글자
}

internal fun checkRange(
    value: Double?,
    range: ClosedFloatingPointRange<Double>,
) {
    if (value != null && value !in range) throw AppException(ErrorCode.SHOT_VALUE_OUT_OF_RANGE)
}
