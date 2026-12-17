package com.viewfinder.member.app

import com.viewfinder.member.domain.RefreshToken
import com.viewfinder.member.outbound.LoginStore
import com.viewfinder.member.outbound.Rotation
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.time.Instant

@Service
internal class RefreshUseCase(
    private val logins: LoginStore,
    private val accessTokens: AccessTokenSupport,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    operator fun invoke(
        refreshToken: String,
        now: Instant = Instant.now(),
    ): Tokens {
        val token = RefreshToken.parse(refreshToken) ?: throw loginAgain()
        val login = logins.find(token) ?: throw loginAgain()
        val next = token.next(login.key)
        when (logins.rotate(token, next, now)) {
            Rotation.OK -> return Tokens(accessTokens.issue(login.memberId), next.value)
            Rotation.GONE -> throw loginAgain()
            Rotation.REUSED -> {
                log.warn("이미 쓴 리프레시 토큰이 다시 와서 로그아웃시킴. 회원 {}", login.memberId)
                throw loginAgain()
            }
        }
    }

    private fun loginAgain() = ResponseStatusException(HttpStatus.UNAUTHORIZED)
}
