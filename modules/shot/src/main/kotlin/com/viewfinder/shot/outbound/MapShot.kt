package com.viewfinder.shot.outbound

import com.viewfinder.shot.domain.Situation
import java.time.LocalDate

internal class MapShot(
    val id: Long,
    val latitude: Double,
    val longitude: Double,
    val isPublic: Boolean,
    val focalLength: Double?,
    val focalLength35mm: Int?,
    val aperture: Double?,
    val situations: Set<Situation>,
    val takenDate: LocalDate?,
    val camera: String?,
)
