package com.viewfinder.common.image

import com.drew.imaging.ImageProcessingException
import com.drew.imaging.jpeg.JpegMetadataReader
import com.drew.metadata.Directory
import com.drew.metadata.Metadata
import com.drew.metadata.exif.ExifIFD0Directory
import com.drew.metadata.exif.ExifSubIFDDirectory
import com.drew.metadata.exif.GpsDirectory
import java.io.IOException
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

private val TAKEN_AT = DateTimeFormatter.ofPattern("uuuu:MM:dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)

fun readMetadata(file: Path): Metadata =
    try {
        JpegMetadataReader.readMetadata(file.toFile())
    } catch (_: ImageProcessingException) {
        Metadata()
    } catch (_: IOException) {
        Metadata()
    }

fun Metadata.orientation(): Int = first<ExifIFD0Directory>()?.getInteger(ExifIFD0Directory.TAG_ORIENTATION) ?: 1

fun Metadata.toPhotoInfo(): PhotoInfo {
    val camera = first<ExifIFD0Directory>()
    val shot = first<ExifSubIFDDirectory>()
    val takenAt = shot?.text(ExifSubIFDDirectory.TAG_DATETIME_ORIGINAL)?.toTakenAt()
    return PhotoInfo(
        takenDate = takenAt?.toLocalDate(),
        takenTime = takenAt?.toLocalTime(),
        camera = camera?.text(ExifIFD0Directory.TAG_MODEL),
        lens = shot?.text(ExifSubIFDDirectory.TAG_LENS_MODEL),
        aperture = shot?.positive(ExifSubIFDDirectory.TAG_FNUMBER),
        shutterSeconds = shot?.positive(ExifSubIFDDirectory.TAG_EXPOSURE_TIME),
        iso = shot?.getInteger(ExifSubIFDDirectory.TAG_ISO_EQUIVALENT)?.takeIf { it > 0 },
        focalLength = shot?.positive(ExifSubIFDDirectory.TAG_FOCAL_LENGTH),
        focalLength35mm = shot?.getInteger(ExifSubIFDDirectory.TAG_35MM_FILM_EQUIV_FOCAL_LENGTH)?.takeIf { it > 0 },
        exposureBias = shot?.number(ExifSubIFDDirectory.TAG_EXPOSURE_BIAS),
        whiteBalance =
            when (shot?.getInteger(ExifSubIFDDirectory.TAG_WHITE_BALANCE_MODE)) {
                0 -> WhiteBalance.AUTO
                1 -> WhiteBalance.MANUAL
                else -> null
            },
        shootingMode =
            when (shot?.getInteger(ExifSubIFDDirectory.TAG_EXPOSURE_PROGRAM)) {
                1 -> ShootingMode.MANUAL
                2 -> ShootingMode.AUTO
                3 -> ShootingMode.APERTURE_PRIORITY
                4 -> ShootingMode.SHUTTER_PRIORITY
                else -> null
            },
        // 위치를 못 잡은 기기는 0, 0이나 지구에 없는 값을 적기도 한다
        location =
            first<GpsDirectory>()
                ?.geoLocation
                ?.takeIf { !it.isZero && it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 }
                ?.let { PhotoLocation(it.latitude, it.longitude) },
    )
}

private inline fun <reified T : Directory> Metadata.first(): T? = getFirstDirectoryOfType(T::class.java)

private fun Directory.text(tag: Int): String? = getString(tag)?.trim { it.isWhitespace() || it == '\u0000' }?.ifEmpty { null }

// 시계를 맞추지 않은 카메라는 0000:00:00처럼 없는 날짜를 적기도 한다
private fun String.toTakenAt(): LocalDateTime? =
    try {
        LocalDateTime.parse(this, TAKEN_AT).takeIf { it.year in 1900..2100 }
    } catch (_: DateTimeParseException) {
        null
    }

// 0으로 나눈 값이 들어 있는 파일도 있다
private fun Directory.number(tag: Int): Double? = getDoubleObject(tag)?.takeIf { it.isFinite() }

private fun Directory.positive(tag: Int): Double? = number(tag)?.takeIf { it > 0 }
