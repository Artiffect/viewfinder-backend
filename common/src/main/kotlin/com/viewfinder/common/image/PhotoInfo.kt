package com.viewfinder.common.image

class PhotoInfo(
    val camera: String?,
    val lens: String?,
    val aperture: Double?,
    val shutterSeconds: Double?,
    val iso: Int?,
    val focalLength: Double?,
    val focalLength35mm: Int?,
    val exposureBias: Double?,
    val whiteBalance: WhiteBalance?,
    val shootingMode: ShootingMode?,
    val location: PhotoLocation?,
)

class PhotoLocation(
    val latitude: Double,
    val longitude: Double,
)

enum class WhiteBalance { AUTO, MANUAL }

enum class ShootingMode { MANUAL, AUTO, APERTURE_PRIORITY, SHUTTER_PRIORITY }
