package com.viewfinder.shot.inbound

import com.viewfinder.common.RsData
import com.viewfinder.shot.app.SaveShotRequest
import com.viewfinder.shot.app.SavedShot
import com.viewfinder.shot.app.ShotFacade
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@RestController
internal class ShotController(
    private val facade: ShotFacade,
) {
    @PostMapping("/api/shots")
    fun save(
        @RequestBody request: SaveShotRequest,
        principal: Principal,
    ): RsData<SavedShot> = RsData(data = facade.save(principal.name.toLong(), request))
}
