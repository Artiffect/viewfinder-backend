package com.viewfinder.shot.app

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import com.viewfinder.common.image.ImageService
import com.viewfinder.common.startOfToday
import com.viewfinder.shot.domain.EditInfo
import com.viewfinder.shot.domain.Location
import com.viewfinder.shot.domain.ShootingInfo
import com.viewfinder.shot.domain.Shot
import com.viewfinder.shot.domain.Situation
import com.viewfinder.shot.outbound.ShotRepository
import org.springframework.stereotype.Service

private const val DAILY_LIMIT = 20

@Service
internal class SaveShotUseCase(
    private val shots: ShotRepository,
    private val images: ImageService,
) {
    operator fun invoke(
        memberId: Long,
        request: SaveShotRequest,
    ): SavedShot {
        shots.lockSaving(memberId)
        if (shots.countByMemberIdAndCreatedAtGreaterThanEqual(memberId, startOfToday()) >= DAILY_LIMIT) {
            throw AppException(ErrorCode.SHOT_DAILY_LIMIT)
        }
        val shot =
            Shot(
                memberId = memberId,
                imageId = request.imageId,
                beforeImageId = request.beforeImageId,
                content = request.content,
                isPublic = request.isPublic,
                situations = request.situations,
                shooting = request.shooting,
                location = request.location,
                unedited = request.unedited,
                edit = request.edit,
            )
        // 늘 같은 순서로 잠가야 동시에 온 요청이 서로를 기다리다 멈추지 않는다
        listOfNotNull(request.imageId, request.beforeImageId).sorted().forEach { images.use(memberId, it) }
        return SavedShot(shots.save(shot).id!!)
    }
}

internal class SaveShotRequest(
    val imageId: Long,
    val beforeImageId: Long? = null,
    val content: String? = null,
    val isPublic: Boolean = false,
    val situations: Set<Situation> = emptySet(),
    val shooting: ShootingInfo? = null,
    val location: Location? = null,
    val unedited: Boolean = false,
    val edit: EditInfo? = null,
)

internal class SavedShot(
    val id: Long,
)
