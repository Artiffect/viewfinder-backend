package com.viewfinder.common.image

import com.drew.lang.Rational
import com.drew.metadata.Metadata
import com.drew.metadata.exif.ExifSubIFDDirectory
import com.drew.metadata.exif.GpsDirectory
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.writeBytes

class PhotoInfoReaderTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun `촬영값, 위치, 방향을 읽는다`() {
        val metadata = readMetadata(resource("exif.jpg"))
        val info = metadata.toPhotoInfo()

        assertThat(metadata.orientation()).isEqualTo(6)
        assertThat(info.camera).isEqualTo("iPhone 14 Pro Max")
        assertThat(info.lens).isEqualTo("iPhone 14 Pro Max back triple camera 6.86mm f/1.78")
        assertThat(info.aperture).isCloseTo(1.78, within(0.001))
        assertThat(info.shutterSeconds).isCloseTo(1.0 / 30, within(0.0001))
        assertThat(info.iso).isEqualTo(2500)
        assertThat(info.focalLength).isCloseTo(6.86, within(0.001))
        assertThat(info.focalLength35mm).isEqualTo(24)
        assertThat(info.exposureBias).isCloseTo(-0.5, within(0.001))
        assertThat(info.whiteBalance).isEqualTo(WhiteBalance.AUTO)
        assertThat(info.shootingMode).isEqualTo(ShootingMode.AUTO)
        // 남반구는 위도가 음수여야 한다
        assertThat(info.location!!.latitude).isCloseTo(-33.8568, within(0.0001))
        assertThat(info.location.longitude).isCloseTo(151.2153, within(0.0001))
    }

    @Test
    fun `위치가 0, 0이면 없는 것으로 본다`() {
        assertThat(readMetadata(resource("exif-zero-location.jpg")).toPhotoInfo().location).isNull()
    }

    @Test
    fun `위도가 90을 넘거나 0으로 나눈 값이면 위치가 없는 것으로 본다`() {
        assertThat(location(Rational(90, 1))!!.latitude).isEqualTo(90.0)
        assertThat(location(Rational(1, 0))).isNull()
        assertThat(location(Rational(91, 1))).isNull()
    }

    @Test
    fun `카메라에 적힌 날짜와 시각을 그대로 읽는다`() {
        val info = takenAt("2026:12:20 17:10:05")

        assertThat(info.takenDate).isEqualTo("2026-12-20")
        assertThat(info.takenTime).isEqualTo("17:10:05")
    }

    @Test
    fun `없는 날짜면 비워 둔다`() {
        listOf("0000:00:00 00:00:00", "0000:01:01 00:00:00", "2026:13:01 10:00:00", "2026:02:30 10:00:00", "").forEach {
            assertThat(takenAt(it).takenDate).describedAs(it).isNull()
        }
    }

    @Test
    fun `정보를 읽을 수 없으면 비워 둔다`() {
        val metadata = readMetadata(folder.resolve("photo").also { it.writeBytes(byteArrayOf(1, 2, 3)) })

        assertThat(metadata.orientation()).isEqualTo(1)
        assertThat(metadata.toPhotoInfo().camera).isNull()
        assertThat(metadata.toPhotoInfo().location).isNull()
    }

    private fun takenAt(text: String): PhotoInfo {
        val exif = ExifSubIFDDirectory()
        exif.setString(ExifSubIFDDirectory.TAG_DATETIME_ORIGINAL, text)
        return Metadata().apply { addDirectory(exif) }.toPhotoInfo()
    }

    private fun location(latitude: Rational): PhotoLocation? {
        val zero = Rational(0, 1)
        val gps = GpsDirectory()
        gps.setString(GpsDirectory.TAG_LATITUDE_REF, "N")
        gps.setRationalArray(GpsDirectory.TAG_LATITUDE, arrayOf(latitude, zero, zero))
        gps.setString(GpsDirectory.TAG_LONGITUDE_REF, "E")
        gps.setRationalArray(GpsDirectory.TAG_LONGITUDE, arrayOf(Rational(127, 1), zero, zero))
        return Metadata().apply { addDirectory(gps) }.toPhotoInfo().location
    }

    private fun resource(name: String) = Path.of(javaClass.getResource("/image/$name")!!.toURI())
}
