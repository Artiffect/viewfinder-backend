package com.viewfinder.common.image

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.event.TransactionalEventListener

/** 다른 모듈이 올린 사진을 쓰거나 지울 때 부른다 */
@Service
class ImageService internal constructor(
    private val images: ImageRepository,
    private val store: ImageStore,
    private val events: ApplicationEventPublisher,
) {
    fun files(imageId: Long): ImageFiles = files(setOf(imageId)).getValue(imageId)

    fun files(imageIds: Set<Long>): Map<Long, ImageFiles> =
        images.findAllById(imageIds).associate { image ->
            image.id!! to
                ImageFiles(
                    id = image.id!!,
                    thumbnailUrl = store.url(image.thumbnailFile),
                    viewUrl = store.url(image.viewFile),
                    zoomUrl = store.url(image.zoomFile),
                    width = image.width,
                    height = image.height,
                )
        }

    @Transactional(propagation = Propagation.MANDATORY)
    fun use(
        memberId: Long,
        imageId: Long,
    ) {
        val image = images.findWithLockById(imageId)
        if (image == null ||
            image.memberId != memberId ||
            image.usedAt != null ||
            image.deletedAt != null
        ) {
            throw AppException(ErrorCode.IMAGE_NOT_FOUND)
        }
        image.use()
    }

    @Transactional(propagation = Propagation.MANDATORY)
    fun delete(imageId: Long) {
        val image = images.findWithLockById(imageId) ?: return
        image.delete()
        events.publishEvent(ImageDeleted(image.files))
    }

    // 저장이 취소되면 파일은 되살릴 수 없어서 DB에 저장된 뒤에 지운다. 실패하면 자동 삭제가 이어서 지운다
    @TransactionalEventListener
    internal fun deleteFiles(event: ImageDeleted) = event.files.forEach(store::delete)
}

class ImageFiles(
    val id: Long,
    val thumbnailUrl: String,
    val viewUrl: String,
    val zoomUrl: String,
    val width: Int,
    val height: Int,
)

internal class ImageDeleted(
    val files: List<String>,
)
