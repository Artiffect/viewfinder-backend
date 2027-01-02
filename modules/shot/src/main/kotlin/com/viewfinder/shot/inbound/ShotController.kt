package com.viewfinder.shot.inbound

import com.viewfinder.common.RsData
import com.viewfinder.shot.app.ChangeShotRequest
import com.viewfinder.shot.app.Feed
import com.viewfinder.shot.app.SaveShotRequest
import com.viewfinder.shot.app.SavedShot
import com.viewfinder.shot.app.ShotDetail
import com.viewfinder.shot.app.ShotFacade
import com.viewfinder.shot.domain.Situation
import com.viewfinder.shot.outbound.MapShot
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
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

    @GetMapping("/api/shots/{id}")
    fun detail(
        @PathVariable id: Long,
        principal: Principal?,
    ): RsData<ShotDetail> = RsData(data = facade.detail(principal?.name?.toLong(), id))

    @GetMapping("/api/shots")
    fun feed(
        @RequestParam beforeId: Long?,
        @RequestParam situation: Situation?,
    ): RsData<Feed> = RsData(data = facade.feed(beforeId, situation))

    @GetMapping("/api/shots/map")
    fun myMap(principal: Principal): RsData<List<MapShot>> = RsData(data = facade.myMap(principal.name.toLong()))

    @PutMapping("/api/shots/{id}")
    fun change(
        @PathVariable id: Long,
        @RequestBody request: ChangeShotRequest,
        principal: Principal,
    ): RsData<Unit?> {
        facade.change(principal.name.toLong(), id, request)
        return RsData(data = null)
    }

    @DeleteMapping("/api/shots/{id}")
    fun delete(
        @PathVariable id: Long,
        principal: Principal,
    ): RsData<Unit?> {
        facade.delete(principal.name.toLong(), id)
        return RsData(data = null)
    }
}
