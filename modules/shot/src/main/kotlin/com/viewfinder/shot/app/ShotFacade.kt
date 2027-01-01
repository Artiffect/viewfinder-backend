package com.viewfinder.shot.app

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
internal class ShotFacade(
    private val saveShot: SaveShotUseCase,
    private val getMyShot: GetMyShotUseCase,
    private val changeShot: ChangeShotUseCase,
    private val deleteShot: DeleteShotUseCase,
) {
    @Transactional
    fun save(
        memberId: Long,
        request: SaveShotRequest,
    ): SavedShot = saveShot(memberId, request)

    @Transactional(readOnly = true)
    fun mine(
        memberId: Long,
        id: Long,
    ): MyShot = getMyShot(memberId, id)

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
