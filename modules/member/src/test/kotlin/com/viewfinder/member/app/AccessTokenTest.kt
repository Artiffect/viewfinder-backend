package com.viewfinder.member.app

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.mock.env.MockEnvironment
import org.springframework.security.oauth2.jwt.JwtValidationException
import java.security.KeyPair
import java.time.Instant
import java.util.Base64

class AccessTokenTest {
    private val config = TokenConfig()
    private val keys = config.tokenKeys(key = "", dev = true, MockEnvironment())
    private val decoder = config.jwtDecoder(keys)
    private val memberId = 1L

    @Test
    fun `10분이 되기 직전까지 회원 번호를 알 수 있다`() {
        val token = issue(Instant.now().minusSeconds(590))

        assertThat(decoder.decode(token).subject).isEqualTo(memberId.toString())
    }

    @Test
    fun `10분이 지나면 거절한다`() {
        val token = issue(Instant.now().minusSeconds(601))

        assertThatThrownBy { decoder.decode(token) }.isInstanceOf(JwtValidationException::class.java)
    }

    @Test
    fun `넣어 준 키로 서명하고 확인한다`() {
        val loaded = config.tokenKeys(key = pem(keys), dev = false, MockEnvironment())

        assertThat(loaded.public).isEqualTo(keys.public)
        assertThat(loaded.private).isEqualTo(keys.private)
    }

    @Test
    fun `개발용이 아닌데 키가 없으면 켜지지 않는다`() {
        assertThatThrownBy { config.tokenKeys(key = "", dev = false, MockEnvironment()) }
            .isInstanceOf(IllegalStateException::class.java)
    }

    @Test
    fun `배포용 키가 있는데 개발용이면 켜지지 않는다`() {
        assertThatThrownBy { config.tokenKeys(key = pem(keys), dev = true, MockEnvironment()) }
            .isInstanceOf(IllegalStateException::class.java)
    }

    @Test
    fun `배포 환경인데 개발용이면 키가 비어 있어도 켜지지 않는다`() {
        val production = MockEnvironment().apply { setActiveProfiles("prod") }

        assertThatThrownBy { config.tokenKeys(key = "", dev = true, production) }
            .isInstanceOf(IllegalStateException::class.java)
    }

    private fun issue(now: Instant) = AccessTokenSupport(config.jwtEncoder(keys)).issue(memberId, now)

    private fun pem(keys: KeyPair): String {
        val body = Base64.getMimeEncoder().encodeToString(keys.private.encoded)
        return "-----BEGIN PRIVATE KEY-----\n$body\n-----END PRIVATE KEY-----"
    }
}
