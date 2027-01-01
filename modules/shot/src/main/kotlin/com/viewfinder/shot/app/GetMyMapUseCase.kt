package com.viewfinder.shot.app

import com.viewfinder.shot.outbound.MapShot
import com.viewfinder.shot.outbound.ShotQueryRepository
import org.springframework.stereotype.Service

@Service
internal class GetMyMapUseCase(
    private val shots: ShotQueryRepository,
) {
    // shortcut: 한 사람의 기록을 한 번에 다 준다. 수만 개가 되어 느려지면 화면 범위로 나눈다
    operator fun invoke(memberId: Long): List<MapShot> = shots.findMapShots(memberId)
}
