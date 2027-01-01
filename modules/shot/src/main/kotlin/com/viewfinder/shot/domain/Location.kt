package com.viewfinder.shot.domain

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import jakarta.persistence.Embeddable

@Embeddable
internal class Location(
    val latitude: Double,
    val longitude: Double,
) {
    fun check() {
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) throw AppException(ErrorCode.SHOT_LOCATION_INVALID)
    }
}
