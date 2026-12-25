package com.viewfinder.common.image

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
    fun `정보를 읽을 수 없으면 비워 둔다`() {
        val metadata = readMetadata(folder.resolve("photo").also { it.writeBytes(byteArrayOf(1, 2, 3)) })

        assertThat(metadata.orientation()).isEqualTo(1)
        assertThat(metadata.toPhotoInfo().camera).isNull()
        assertThat(metadata.toPhotoInfo().location).isNull()
    }

    private fun resource(name: String) = Path.of(javaClass.getResource("/image/$name")!!.toURI())
}
