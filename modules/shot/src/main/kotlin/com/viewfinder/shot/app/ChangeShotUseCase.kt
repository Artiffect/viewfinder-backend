package com.viewfinder.shot.app

import com.viewfinder.common.image.ImageService
import com.viewfinder.shot.domain.EditInfo
import com.viewfinder.shot.domain.Location
import com.viewfinder.shot.domain.ShootingInfo
import com.viewfinder.shot.domain.Situation
import org.springframework.stereotype.Service

@Service
internal class ChangeShotUseCase(
    private val support: ShotSupport,
    private val images: ImageService,
) {
    operator fun invoke(
        memberId: Long,
        id: Long,
        request: ChangeShotRequest,
    ) {
        val shot = support.findMineWithLock(memberId, id)
        val oldBefore = shot.beforeImageId
        shot.change(
            beforeImageId = request.beforeImageId,
            content = request.content,
            isPublic = request.isPublic,
            situations = request.situations,
            shooting = request.shooting,
            location = request.location,
            unedited = request.unedited,
            edit = request.edit,
        )
        if (request.beforeImageId != oldBefore) {
            request.beforeImageId?.let { images.use(memberId, it) }
            oldBefore?.let(images::delete)
        }
    }
}

// 빠진 값은 지운다. 공개 여부가 실수로 바뀌지 않게 isPublic과 unedited는 꼭 받는다
internal class ChangeShotRequest(
    val beforeImageId: Long?,
    val content: String?,
    val isPublic: Boolean,
    val situations: Set<Situation> = emptySet(),
    val shooting: ShootingInfo?,
    val location: Location?,
    val unedited: Boolean,
    val edit: EditInfo?,
)
