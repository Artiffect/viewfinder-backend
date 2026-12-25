package com.viewfinder.shot.domain

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import com.viewfinder.common.image.ShootingMode
import com.viewfinder.common.image.WhiteBalance
import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import java.time.LocalDate
import java.time.LocalTime

@Embeddable
internal class ShootingInfo(
    val takenDate: LocalDate? = null,
    val takenTime: LocalTime? = null,
    val camera: String? = null,
    val lens: String? = null,
    val aperture: Double? = null,
    val shutterSeconds: Double? = null,
    val iso: Int? = null,
    val focalLength: Double? = null,
    @Column(name = "focal_length_35mm")
    val focalLength35mm: Int? = null,
    val exposureBias: Double? = null,
    @Enumerated(EnumType.STRING)
    val whiteBalance: WhiteBalance? = null,
    @Enumerated(EnumType.STRING)
    val shootingMode: ShootingMode? = null,
    @Enumerated(EnumType.STRING)
    val situation: Situation? = null,
) {
    fun check() {
        takenDate?.let { if (it.year !in 1900..2100) throw AppException(ErrorCode.SHOT_VALUE_OUT_OF_RANGE) }
        checkText(camera, 100)
        checkText(lens, 100)
        listOf(aperture, shutterSeconds, iso?.toDouble(), focalLength, focalLength35mm?.toDouble())
            .forEach { checkRange(it, Double.MIN_VALUE..1_000_000.0) }
        checkRange(exposureBias, -100.0..100.0)
    }
}

internal enum class Situation { LANDSCAPE, NIGHT, SUNRISE_SUNSET, PORTRAIT, STREET, INDOOR }
