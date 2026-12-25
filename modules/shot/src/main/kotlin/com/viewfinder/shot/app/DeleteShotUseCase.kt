package com.viewfinder.shot.app

import com.viewfinder.common.image.ImageService
import com.viewfinder.shot.outbound.ShotRepository
import org.springframework.stereotype.Service

@Service
internal class DeleteShotUseCase(
    private val support: ShotSupport,
    private val shots: ShotRepository,
    private val images: ImageService,
) {
    operator fun invoke(
        memberId: Long,
        id: Long,
    ) {
        val shot = support.findMineWithLock(memberId, id)
        shots.delete(shot)
        images.delete(shot.imageId)
        shot.beforeImageId?.let(images::delete)
    }
}
