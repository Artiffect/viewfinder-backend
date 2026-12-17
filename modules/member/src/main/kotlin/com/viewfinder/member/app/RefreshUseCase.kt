package com.viewfinder.member.app

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import com.viewfinder.member.domain.RefreshToken
import com.viewfinder.member.outbound.LoginStore
import com.viewfinder.member.outbound.Rotation
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant

@Service
internal class RefreshUseCase(
    private val logins: LoginStore,
    private val accessTokens: AccessTokenSupport,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    operator fun invoke(
        refreshToken: String,
        now: Instant? = null,
    ): Tokens {
        val token = RefreshToken.parse(refreshToken) ?: throw loginAgain()
        val login = logins.find(token) ?: throw loginAgain()
        val next = token.next(login.key)
        // Redis에서 찾는 시간이 10초 유예에서 빠지지 않게, 바꾸기 직전의 시각을 쓴다
        when (logins.rotate(token, next, now ?: Instant.now())) {
            Rotation.OK -> return Tokens(accessTokens.issue(login.memberId), next.value)
            Rotation.GONE -> throw loginAgain()
            Rotation.REUSED -> {
                log.warn("이미 쓴 리프레시 토큰이 다시 와서 로그아웃시킴. 회원 {}", login.memberId)
                throw loginAgain()
            }
        }
    }

    private fun loginAgain() = AppException(ErrorCode.LOGIN_REQUIRED)
}
