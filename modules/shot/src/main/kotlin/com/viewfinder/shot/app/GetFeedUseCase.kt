package com.viewfinder.shot.app

import com.viewfinder.common.image.ImageFiles
import com.viewfinder.common.image.ImageService
import com.viewfinder.member.api.Author
import com.viewfinder.member.api.MemberApi
import com.viewfinder.shot.domain.EditInfo
import com.viewfinder.shot.domain.ShootingInfo
import com.viewfinder.shot.domain.Situation
import com.viewfinder.shot.outbound.ShotQueryRepository
import org.springframework.stereotype.Service
import java.time.Instant

private const val PAGE_SIZE = 10

@Service
internal class GetFeedUseCase(
    private val shots: ShotQueryRepository,
    private val images: ImageService,
    private val members: MemberApi,
) {
    operator fun invoke(
        beforeId: Long?,
        situation: Situation?,
    ): Feed {
        // 하나 더 가져와서 다음이 있는지 본다
        val found = shots.findPublicShots(beforeId, situation, PAGE_SIZE + 1L)
        val page = found.take(PAGE_SIZE)
        val files = images.files(page.map { it.imageId }.toSet())
        val authors = members.authors(page.map { it.memberId }.toSet())
        return Feed(
            shots =
                page.map {
                    FeedShot(
                        id = it.id!!,
                        author = authors.getValue(it.memberId),
                        image = files.getValue(it.imageId),
                        hasBeforeImage = it.beforeImageId != null,
                        content = it.content,
                        situations = it.situations,
                        shooting = it.shooting,
                        hasLocation = it.location != null,
                        unedited = it.unedited,
                        edit = it.edit,
                        createdAt = it.createdAt,
                    )
                },
            nextBeforeId = if (found.size > PAGE_SIZE) page.last().id else null,
        )
    }
}

internal class Feed(
    val shots: List<FeedShot>,
    val nextBeforeId: Long?,
)

// 좌표는 상세에서만 보낸다. 피드만 훑어 여러 사람의 위치를 모으지 못하게 한다
internal class FeedShot(
    val id: Long,
    val author: Author,
    val image: ImageFiles,
    val hasBeforeImage: Boolean,
    val content: String?,
    val situations: Set<Situation>,
    val shooting: ShootingInfo?,
    val hasLocation: Boolean,
    val unedited: Boolean,
    val edit: EditInfo?,
    val createdAt: Instant,
)
