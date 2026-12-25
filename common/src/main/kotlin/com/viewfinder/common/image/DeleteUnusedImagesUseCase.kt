package com.viewfinder.common.image

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Duration
import java.time.Instant

@Service
internal class DeleteUnusedImagesUseCase(
    private val images: ImageRepository,
    private val store: ImageStore,
    private val transaction: TransactionTemplate,
) {
    // 저장소 오류로 멈추면 기록이 남아 있어서 다음 시간에 이어서 지운다
    @Scheduled(cron = "0 0 * * * *")
    operator fun invoke() {
        images.findUnusedIds(Instant.now() - Duration.ofDays(1)).forEach { id ->
            // 지운 파일은 되살릴 수 없어서, 못 쓰는 사진으로 먼저 저장한 뒤에 지운다
            transaction.execute { markDeleted(id) }?.let { image ->
                image.files.forEach(store::delete)
                images.delete(image)
            }
        }
    }

    // 찾은 뒤에 기록에 쓰였을 수 있어서 잠그고 다시 확인한다
    private fun markDeleted(id: Long): Image? = images.findWithLockById(id)?.takeIf { it.isUnused }?.also { it.delete() }
}
