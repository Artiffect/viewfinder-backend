package com.viewfinder.shot.app

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import com.viewfinder.shot.domain.Shot
import com.viewfinder.shot.outbound.ShotRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service

@Service
internal class ShotSupport(
    private val shots: ShotRepository,
) {
    // 남의 비공개 기록도 없는 것과 똑같이 답해서, 그런 기록이 있다는 것을 알 수 없게 한다
    fun findVisible(
        viewerId: Long?,
        id: Long,
    ): Shot = shots.findByIdOrNull(id)?.takeIf { it.isPublic || it.memberId == viewerId } ?: throw AppException(ErrorCode.SHOT_NOT_FOUND)

    // 같은 기록을 동시에 고치면 안 쓰는 사진이 남을 수 있어서 한 번에 하나씩 고친다
    fun findMineWithLock(
        memberId: Long,
        id: Long,
    ): Shot = shots.findWithLockByIdAndMemberId(id, memberId) ?: throw AppException(ErrorCode.SHOT_NOT_FOUND)
}
