package com.viewfinder.member.inbound

import com.viewfinder.member.app.AuthFacade
import com.viewfinder.member.app.Tokens
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
internal class AuthController(
    private val facade: AuthFacade,
) {
    @PostMapping("/api/auth/refresh")
    fun refresh(
        @RequestBody request: RefreshTokenRequest,
    ): Tokens = facade.refresh(request.refreshToken)

    @PostMapping("/api/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(
        @RequestBody request: RefreshTokenRequest,
    ) = facade.logout(request.refreshToken)
}

// data class로 만들면 로그에 토큰이 그대로 찍힐 수 있다
internal class RefreshTokenRequest(
    val refreshToken: String,
)
