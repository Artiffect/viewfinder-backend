package com.viewfinder.shot.app

import com.viewfinder.shot.domain.Situation
import com.viewfinder.shot.outbound.MapShot
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
internal class ShotFacade(
    private val saveShot: SaveShotUseCase,
    private val getShot: GetShotUseCase,
    private val getFeed: GetFeedUseCase,
    private val getMyMap: GetMyMapUseCase,
    private val changeShot: ChangeShotUseCase,
    private val deleteShot: DeleteShotUseCase,
) {
    @Transactional
    fun save(
        memberId: Long,
        request: SaveShotRequest,
    ): SavedShot = saveShot(memberId, request)

    @Transactional(readOnly = true)
    fun detail(
        viewerId: Long?,
        id: Long,
    ): ShotDetail = getShot(viewerId, id)

    @Transactional(readOnly = true)
    fun feed(
        beforeId: Long?,
        situation: Situation?,
    ): Feed = getFeed(beforeId, situation)

    @Transactional(readOnly = true)
    fun myMap(memberId: Long): List<MapShot> = getMyMap(memberId)

    @Transactional
    fun change(
        memberId: Long,
        id: Long,
        request: ChangeShotRequest,
    ) = changeShot(memberId, id, request)

    @Transactional
    fun delete(
        memberId: Long,
        id: Long,
    ) = deleteShot(memberId, id)
}
