package com.viewfinder.shot.app

import com.viewfinder.common.image.ImageFiles
import com.viewfinder.common.image.ImageService
import com.viewfinder.member.api.Author
import com.viewfinder.member.api.MemberApi
import com.viewfinder.shot.domain.EditInfo
import com.viewfinder.shot.domain.Location
import com.viewfinder.shot.domain.ShootingInfo
import com.viewfinder.shot.domain.Situation
import org.springframework.stereotype.Service
import java.time.Instant

@Service
internal class GetShotUseCase(
    private val support: ShotSupport,
    private val images: ImageService,
    private val members: MemberApi,
) {
    operator fun invoke(
        viewerId: Long?,
        id: Long,
    ): ShotDetail {
        val shot = support.findVisible(viewerId, id)
        return ShotDetail(
            id = id,
            author = members.author(shot.memberId),
            isMine = shot.memberId == viewerId,
            image = images.files(shot.imageId),
            beforeImage = shot.beforeImageId?.let(images::files),
            content = shot.content,
            isPublic = shot.isPublic,
            situations = shot.situations,
            shooting = shot.shooting,
            location = shot.location,
            unedited = shot.unedited,
            edit = shot.edit,
            createdAt = shot.createdAt,
        )
    }
}

internal class ShotDetail(
    val id: Long,
    val author: Author,
    val isMine: Boolean,
    val image: ImageFiles,
    val beforeImage: ImageFiles?,
    val content: String?,
    val isPublic: Boolean,
    val situations: Set<Situation>,
    val shooting: ShootingInfo?,
    val location: Location?,
    val unedited: Boolean,
    val edit: EditInfo?,
    val createdAt: Instant,
)
