package com.viewfinder.common.image

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant

@Service
internal class DeleteUnusedImagesUseCase(
    private val images: ImageRepository,
    private val store: ImageStore,
) {
    // 저장소 오류로 멈추면 기록이 남아 있어서 다음 시간에 이어서 지운다
    @Scheduled(cron = "0 0 * * * *")
    operator fun invoke() {
        images.findByUsedAtIsNullAndCreatedAtBefore(Instant.now() - Duration.ofDays(1)).forEach {
            it.files.forEach(store::delete)
            images.delete(it)
        }
    }
}
