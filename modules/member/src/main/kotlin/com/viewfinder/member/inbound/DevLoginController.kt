package com.viewfinder.member.inbound

import com.viewfinder.common.RsData
import com.viewfinder.member.app.DevAccount
import com.viewfinder.member.app.DevLoginFacade
import com.viewfinder.member.app.Tokens
import org.springframework.context.annotation.Profile
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
@Profile("dev", "test")
internal class DevLoginController(
    private val facade: DevLoginFacade,
) {
    @PostMapping("/api/dev/login")
    fun login(
        @RequestBody request: DevLoginRequest,
    ): RsData<Tokens> = RsData(data = facade.login(request.account))
}

internal data class DevLoginRequest(
    val account: DevAccount,
)
