package com.viewfinder.member.inbound

import com.viewfinder.member.app.DevAccount
import com.viewfinder.member.app.DevLoginFacade
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
@ConditionalOnBooleanProperty("viewfinder.dev")
internal class DevLoginController(
    private val facade: DevLoginFacade,
) {
    @PostMapping("/api/dev/login")
    fun login(
        @RequestBody request: DevLoginRequest,
    ) = LoginResponse(facade.login(request.account))
}

internal data class DevLoginRequest(
    val account: DevAccount,
)

internal data class LoginResponse(
    val accessToken: String,
)
