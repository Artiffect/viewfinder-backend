package com.viewfinder.common.image

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.IOException
import java.nio.file.Path
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import kotlin.io.path.inputStream
import kotlin.math.roundToInt

private const val MAX_PIXELS = 50_000_000L
private const val MAX_SCANS = 30
private const val START = 0xD8
private const val END = 0xD9
private const val SCAN = 0xDA
private const val JPEG_QUALITY = 0.85f

fun resizeJpeg(
    file: Path,
    orientation: Int,
): ResizedImage {
    checkScans(file)
    // 원본은 메모리를 많이 쓰므로 변수에 담지 않고 바로 줄인다
    val zoom = readJpeg(file).shrinkTo(3840).rotate(orientation)
    val view = zoom.shrinkTo(2048)
    val thumbnail = view.shrinkTo(480)
    return ResizedImage(zoom.toJpeg(), view.toJpeg(), thumbnail.toJpeg(), zoom.width, zoom.height)
}

// JPEG는 같은 사진을 여러 겹으로 나눠 담을 수 있다. 보통 10겹쯤인데, 작은 파일에 수십만 겹을 넣으면 푸는 데 몇 시간이 걸린다
private fun checkScans(file: Path) {
    DataInputStream(file.inputStream().buffered()).use { input ->
        var scans = 0
        while (true) {
            if (input.read().also { if (it == -1) return } != 0xFF) continue
            var marker = input.read()
            while (marker == 0xFF) marker = input.read()
            when (marker) {
                -1, END -> return
                0x00, 0x01, in 0xD0..START -> continue // 길이가 없는 표시
                SCAN -> if (++scans > MAX_SCANS) throw AppException(ErrorCode.IMAGE_NOT_JPEG)
            }
            try {
                input.skipNBytes(input.readUnsignedShort() - 2L)
            } catch (_: EOFException) {
                return
            }
        }
    }
}

private fun readJpeg(file: Path): BufferedImage =
    ImageIO.createImageInputStream(file.toFile()).use { input ->
        val reader =
            ImageIO.getImageReaders(input).asSequence().firstOrNull { it.formatName.equals("jpeg", ignoreCase = true) }
                ?: throw AppException(ErrorCode.IMAGE_NOT_JPEG)
        try {
            reader.setInput(input, true, true)
            // 펼치면 메모리가 커지므로 크기부터 확인한다
            if (reader.getWidth(0).toLong() * reader.getHeight(0) > MAX_PIXELS) {
                throw AppException(ErrorCode.IMAGE_TOO_LARGE)
            }
            reader.read(0)
        } catch (_: IOException) {
            throw AppException(ErrorCode.IMAGE_NOT_JPEG)
        } finally {
            reader.dispose()
        }
    }

// 한 번에 많이 줄이면 무늬가 깨져서 절반씩 줄인다
private fun BufferedImage.shrinkTo(max: Int): BufferedImage {
    var image = this
    while (maxOf(image.width, image.height) > max) {
        val longSide = maxOf(image.width, image.height)
        val scale = maxOf(max, (longSide + 1) / 2) / longSide.toDouble()
        val width = (image.width * scale).roundToInt().coerceAtLeast(1)
        val height = (image.height * scale).roundToInt().coerceAtLeast(1)
        image =
            image.drawTo(
                width,
                height,
                AffineTransform.getScaleInstance(width / image.width.toDouble(), height / image.height.toDouble()),
            )
    }
    return image
}

// 휴대폰은 사진을 돌리지 않고 방향 번호(1~8)만 적어 둔다
private fun BufferedImage.rotate(orientation: Int): BufferedImage {
    val w = width.toDouble()
    val h = height.toDouble()
    val transform =
        when (orientation) {
            2 -> AffineTransform(-1.0, 0.0, 0.0, 1.0, w, 0.0)
            3 -> AffineTransform(-1.0, 0.0, 0.0, -1.0, w, h)
            4 -> AffineTransform(1.0, 0.0, 0.0, -1.0, 0.0, h)
            5 -> AffineTransform(0.0, 1.0, 1.0, 0.0, 0.0, 0.0)
            6 -> AffineTransform(0.0, 1.0, -1.0, 0.0, h, 0.0)
            7 -> AffineTransform(0.0, -1.0, -1.0, 0.0, h, w)
            8 -> AffineTransform(0.0, -1.0, 1.0, 0.0, 0.0, w)
            else -> return this
        }
    return if (orientation >= 5) drawTo(height, width, transform) else drawTo(width, height, transform)
}

private fun BufferedImage.drawTo(
    width: Int,
    height: Int,
    transform: AffineTransform,
): BufferedImage {
    val result = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    val graphics = result.createGraphics()
    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
    graphics.drawImage(this, transform, null)
    graphics.dispose()
    return result
}

private fun BufferedImage.toJpeg(): ByteArray {
    val output = ByteArrayOutputStream()
    val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
    try {
        val param = writer.defaultWriteParam
        param.compressionMode = ImageWriteParam.MODE_EXPLICIT
        param.compressionQuality = JPEG_QUALITY
        ImageIO.createImageOutputStream(output).use {
            writer.output = it
            writer.write(null, IIOImage(this, null, null), param)
        }
    } finally {
        writer.dispose()
    }
    return output.toByteArray()
}
