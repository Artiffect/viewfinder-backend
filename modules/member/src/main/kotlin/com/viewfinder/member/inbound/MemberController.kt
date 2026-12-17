package com.viewfinder.member.inbound

import com.viewfinder.common.RsData
import com.viewfinder.member.app.MemberFacade
import com.viewfinder.member.app.MyInfo
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@RestController
internal class MemberController(
    private val facade: MemberFacade,
) {
    @GetMapping("/api/members/me")
    fun me(principal: Principal): RsData<MyInfo> = RsData(data = facade.me(principal.name.toLong()))
}
