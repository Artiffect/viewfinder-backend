package com.viewfinder.shot.domain

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import jakarta.persistence.Embeddable

@Embeddable
internal class EditInfo(
    val app: String? = null,
    val exposure: Double? = null,
    val contrast: Double? = null,
    val highlights: Double? = null,
    val shadows: Double? = null,
    val whites: Double? = null,
    val blacks: Double? = null,
    val temperature: Double? = null,
    val tint: Double? = null,
    val saturation: Double? = null,
    val sharpness: Double? = null,
    val memo: String? = null,
) {
    fun check() {
        if (app.isNullOrBlank()) throw AppException(ErrorCode.SHOT_EDIT_APP_REQUIRED)
        checkLength(app, 100)
        checkLength(memo, 500)
        listOf(exposure, contrast, highlights, shadows, whites, blacks, tint, saturation, sharpness)
            .forEach { checkRange(it, -100.0..150.0) }
        checkRange(temperature, -100.0..50_000.0) // 5500K처럼 적는 앱도 있다
    }
}
