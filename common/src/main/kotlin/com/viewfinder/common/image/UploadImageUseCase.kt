package com.viewfinder.common.image

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.util.unit.DataSize
import java.nio.file.Path
import java.time.LocalDate
import java.time.ZoneId

private const val DAILY_LIMIT = 40
private val KOREA = ZoneId.of("Asia/Seoul")

@Service
internal class UploadImageUseCase(
    private val images: ImageRepository,
    private val store: ImageStore,
    @Value("\${viewfinder.image.max-total-size}") private val maxTotalSize: DataSize,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    operator fun invoke(
        memberId: Long,
        file: Path,
    ): UploadedImage {
        checkDailyLimit(memberId)
        val metadata = readMetadata(file)
        val resized = resizeJpeg(file, metadata.orientation())
        val size = resized.zoom.size.toLong() + resized.view.size + resized.thumbnail.size
        checkTotalSize(size)

        // 파일보다 먼저 저장한다. 도중에 서버가 꺼져도 어떤 파일을 지워야 하는지 남는다
        val image = images.save(Image(memberId, size, resized.width, resized.height))
        saveFiles(image, resized)
        return UploadedImage(
            id = image.id!!,
            thumbnailUrl = store.url(image.thumbnailFile),
            viewUrl = store.url(image.viewFile),
            zoomUrl = store.url(image.zoomFile),
            width = image.width,
            height = image.height,
            info = metadata.toPhotoInfo(),
        )
    }

    private fun checkDailyLimit(memberId: Long) {
        val today = LocalDate.now(KOREA).atStartOfDay(KOREA).toInstant()
        if (images.countByMemberIdAndCreatedAtGreaterThanEqual(memberId, today) >= DAILY_LIMIT) {
            throw AppException(ErrorCode.IMAGE_DAILY_LIMIT)
        }
    }

    private fun checkTotalSize(size: Long) {
        val total = images.totalSize() + size
        if (total > maxTotalSize.toBytes()) {
            log.warn("사진 저장량이 한도 {}MB에 닿아 올리기를 막음", maxTotalSize.toMegabytes())
            throw AppException(ErrorCode.IMAGE_STORAGE_FULL)
        }
    }

    private fun saveFiles(
        image: Image,
        resized: ResizedImage,
    ) {
        try {
            store.save(image.zoomFile, resized.zoom)
            store.save(image.viewFile, resized.view)
            store.save(image.thumbnailFile, resized.thumbnail)
        } catch (e: RuntimeException) {
            log.error("사진 저장 실패. 사진 {}", image.id, e)
            remove(image)
            throw AppException(ErrorCode.SERVICE_UNAVAILABLE)
        }
    }

    private fun remove(image: Image) {
        try {
            listOf(image.zoomFile, image.viewFile, image.thumbnailFile).forEach(store::delete)
            images.delete(image)
        } catch (e: RuntimeException) {
            log.warn("저장하다 만 사진을 지우지 못함. 사진 {}", image.id, e)
        }
    }
}

internal class UploadedImage(
    val id: Long,
    val thumbnailUrl: String,
    val viewUrl: String,
    val zoomUrl: String,
    val width: Int,
    val height: Int,
    val info: PhotoInfo,
)
