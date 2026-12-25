package com.viewfinder.common.image

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.file.Path
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import kotlin.io.path.writeBytes

class ImageResizerTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun `세 크기로 줄이고 비율을 지킨다`() {
        val result = resizeJpeg(save(picture(4000, 3000)), orientation = 1)

        assertThat(size(result.zoom)).isEqualTo(3840 to 2880)
        assertThat(size(result.view)).isEqualTo(2048 to 1536)
        assertThat(size(result.thumbnail)).isEqualTo(480 to 360)
    }

    @Test
    fun `작은 사진은 늘리지 않는다`() {
        val result = resizeJpeg(save(picture(480, 300)), orientation = 1)

        assertThat(size(result.zoom)).isEqualTo(480 to 300)
        assertThat(size(result.thumbnail)).isEqualTo(480 to 300)
    }

    // 원본은 왼쪽 위만 빨간색이다. 방향마다 빨간색이 가야 할 곳을 확인한다
    @ParameterizedTest
    @CsvSource("1,L,T", "2,R,T", "3,R,B", "4,L,B", "5,L,T", "6,R,T", "7,R,B", "8,L,B")
    fun `방향 번호대로 돌린다`(
        orientation: Int,
        x: String,
        y: String,
    ) {
        val image = read(resizeJpeg(save(picture(200, 100)), orientation).zoom)

        assertThat(image.width to image.height).isEqualTo(if (orientation >= 5) 100 to 200 else 200 to 100)
        val color = Color(image.getRGB(if (x == "L") 10 else image.width - 10, if (y == "T") 10 else image.height - 10))
        assertThat(color.red).isGreaterThan(200)
        assertThat(color.blue).isLessThan(60)
    }

    @Test
    fun `원본에 든 정보는 남기지 않는다`() {
        val info = "Exif secret-location".toByteArray()
        val jpeg = jpeg(picture(200, 100))
        val withInfo =
            jpeg.copyOfRange(0, 2) + byteArrayOf(0xFF.toByte(), 0xE1.toByte(), 0, (info.size + 2).toByte()) + info +
                jpeg.copyOfRange(2, jpeg.size)

        val result = resizeJpeg(save(withInfo), orientation = 1)

        listOf(result.zoom, result.view, result.thumbnail).forEach {
            assertThat(String(it, Charsets.ISO_8859_1)).doesNotContain("Exif", "secret-location")
        }
    }

    @Test
    fun `5천만 화소를 넘으면 펼치기 전에 거절한다`() {
        assertThatThrownBy { resizeJpeg(save(withSize(jpeg(picture(200, 100)), 10_000, 5_001)), 1) }
            .isInstanceOfSatisfying(AppException::class.java) { assertThat(it.code).isEqualTo(ErrorCode.IMAGE_TOO_LARGE) }
    }

    @Test
    fun `JPEG가 아니거나 깨진 파일은 거절한다`() {
        val png = ByteArrayOutputStream().also { ImageIO.write(picture(200, 100), "png", it) }.toByteArray()
        val broken = jpeg(picture(200, 100)).copyOf(100)

        listOf(png, broken, "사진 아님".toByteArray()).forEach { bytes ->
            assertThatThrownBy { resizeJpeg(save(bytes), 1) }
                .isInstanceOfSatisfying(AppException::class.java) { assertThat(it.code).isEqualTo(ErrorCode.IMAGE_NOT_JPEG) }
        }
    }

    @Test
    fun `30겹을 넘는 JPEG는 풀기 전에 거절한다`() {
        resizeJpeg(save(layered(30)), 1)

        assertThatThrownBy { resizeJpeg(save(layered(31)), 1) }
            .isInstanceOfSatisfying(AppException::class.java) { assertThat(it.code).isEqualTo(ErrorCode.IMAGE_NOT_JPEG) }
    }

    private fun picture(
        width: Int,
        height: Int,
    ) = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB).apply {
        val graphics = createGraphics()
        graphics.color = Color.BLUE
        graphics.fillRect(0, 0, width, height)
        graphics.color = Color.RED
        graphics.fillRect(0, 0, width / 2, height / 2)
        graphics.dispose()
    }

    private fun jpeg(image: BufferedImage) = ByteArrayOutputStream().also { ImageIO.write(image, "jpeg", it) }.toByteArray()

    private fun save(image: BufferedImage) = save(jpeg(image))

    private fun save(bytes: ByteArray) = folder.resolve("photo").also { it.writeBytes(bytes) }

    private fun read(bytes: ByteArray) = ImageIO.read(bytes.inputStream())

    private fun size(bytes: ByteArray) = read(bytes).let { it.width to it.height }

    // 여러 겹 JPEG를 만들고 마지막 겹을 되풀이해 겹 수를 맞춘다
    private fun layered(count: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
        ImageIO.createImageOutputStream(output).use {
            writer.output = it
            val param = writer.defaultWriteParam.apply { progressiveMode = ImageWriteParam.MODE_DEFAULT }
            writer.write(null, IIOImage(picture(200, 100), null, null), param)
        }
        val jpeg = output.toByteArray()
        val layers = (0 until jpeg.size - 1).filter { jpeg[it] == 0xFF.toByte() && jpeg[it + 1] == 0xDA.toByte() }
        val end = jpeg.size - 2
        return (layers.size until count).fold(jpeg.copyOf(end)) { bytes, _ -> bytes + jpeg.copyOfRange(layers.last(), end) } +
            jpeg.copyOfRange(end, jpeg.size)
    }

    // JPEG 앞부분에 적힌 가로세로만 바꾼다
    private fun withSize(
        jpeg: ByteArray,
        width: Int,
        height: Int,
    ): ByteArray {
        val start = (0 until jpeg.size - 1).first { jpeg[it] == 0xFF.toByte() && jpeg[it + 1] == 0xC0.toByte() }
        listOf(height shr 8, height, width shr 8, width).forEachIndexed { i, value -> jpeg[start + 5 + i] = value.toByte() }
        return jpeg
    }
}
