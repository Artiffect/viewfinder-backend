package com.viewfinder.shot.app

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
internal class ShotFacade(
    private val saveShot: SaveShotUseCase,
) {
    @Transactional
    fun save(
        memberId: Long,
        request: SaveShotRequest,
    ): SavedShot = saveShot(memberId, request)
}
