package com.viewfinder.shot.domain

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode

internal fun checkLength(
    text: String?,
    max: Int,
) {
    if (text != null && text.length > max) throw AppException(ErrorCode.SHOT_TEXT_TOO_LONG)
}

internal fun checkRange(
    value: Double?,
    range: ClosedFloatingPointRange<Double>,
) {
    if (value != null && value !in range) throw AppException(ErrorCode.SHOT_VALUE_OUT_OF_RANGE)
}
