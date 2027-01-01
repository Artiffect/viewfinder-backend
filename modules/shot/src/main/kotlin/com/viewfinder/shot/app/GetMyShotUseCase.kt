package com.viewfinder.shot.app

import com.viewfinder.common.image.ImageFiles
import com.viewfinder.common.image.ImageService
import com.viewfinder.shot.domain.EditInfo
import com.viewfinder.shot.domain.Location
import com.viewfinder.shot.domain.ShootingInfo
import org.springframework.stereotype.Service
import java.time.Instant

@Service
internal class GetMyShotUseCase(
    private val support: ShotSupport,
    private val images: ImageService,
) {
    operator fun invoke(
        memberId: Long,
        id: Long,
    ): MyShot {
        val shot = support.findMine(memberId, id)
        return MyShot(
            id = id,
            image = images.files(shot.imageId),
            beforeImage = shot.beforeImageId?.let(images::files),
            content = shot.content,
            isPublic = shot.isPublic,
            shooting = shot.shooting,
            location = shot.location,
            unedited = shot.unedited,
            edit = shot.edit,
            createdAt = shot.createdAt,
        )
    }
}

internal class MyShot(
    val id: Long,
    val image: ImageFiles,
    val beforeImage: ImageFiles?,
    val content: String?,
    val isPublic: Boolean,
    val shooting: ShootingInfo?,
    val location: Location?,
    val unedited: Boolean,
    val edit: EditInfo?,
    val createdAt: Instant,
)
