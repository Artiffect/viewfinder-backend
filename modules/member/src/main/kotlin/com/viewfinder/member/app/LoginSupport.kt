package com.viewfinder.member.app

import com.viewfinder.member.domain.RefreshToken
import com.viewfinder.member.outbound.LoginStore
import org.springframework.stereotype.Component

@Component
internal class LoginSupport(
    private val logins: LoginStore,
    private val accessTokens: AccessTokenSupport,
) {
    fun start(memberId: Long): Tokens {
        val token = RefreshToken.create()
        logins.save(token, memberId)
        return Tokens(accessTokens.issue(memberId), token.value)
    }
}

// data class로 만들면 로그에 토큰이 그대로 찍힐 수 있다
internal class Tokens(
    val accessToken: String,
    val refreshToken: String,
)
