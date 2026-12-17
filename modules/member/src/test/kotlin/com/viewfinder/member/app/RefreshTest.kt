package com.viewfinder.member.app

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import com.viewfinder.member.outbound.LoginStore
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.mock.env.MockEnvironment
import org.testcontainers.containers.GenericContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.Instant

@Testcontainers
class RefreshTest {
    private val connection =
        LettuceConnectionFactory(redis.host, redis.firstMappedPort).apply {
            afterPropertiesSet()
            start()
        }
    private val template = StringRedisTemplate(connection)
    private val logins = LoginStore(template)
    private val accessTokens =
        TokenConfig().run {
            AccessTokenSupport(jwtEncoder(tokenKeys(key = "", MockEnvironment().apply { setActiveProfiles("dev") })))
        }
    private val refresh = RefreshUseCase(logins, accessTokens)
    private val now = Instant.now()
    private val first = LoginSupport(logins, accessTokens).start(memberId = 1).refreshToken

    @AfterEach
    fun close() = connection.destroy()

    @Test
    fun `쓸 때마다 바뀌고, 직전 토큰이 10초까지 다시 오면 같은 새 토큰을 준다`() {
        val second = refresh(first, now).refreshToken

        assertThat(second).isNotEqualTo(first)
        assertThat(refresh(first, now.plusSeconds(10)).refreshToken).isEqualTo(second)
        assertThat(refresh(second, now.plusSeconds(11)).refreshToken).isNotEqualTo(second)
    }

    @Test
    fun `10초가 지나 다시 오면 새 토큰까지 못 쓰게 한다`() {
        val second = refresh(first, now).refreshToken

        assertLoginAgain(first, now.plusMillis(10_001))
        assertLoginAgain(second, now.plusMillis(10_001))
    }

    @Test
    fun `로그인은 14일 뒤에 지워진다`() {
        val key = "member:login:${first.substringBefore('.')}"

        assertThat(template.getExpire(key)).isBetween(14 * DAY - 60, 14 * DAY)
    }

    @Test
    fun `모양이 틀린 토큰은 거절한다`() {
        assertLoginAgain("가짜", now)
    }

    private fun assertLoginAgain(
        token: String,
        at: Instant,
    ) {
        assertThatThrownBy { refresh(token, at) }
            .isInstanceOfSatisfying(AppException::class.java) { assertThat(it.code).isEqualTo(ErrorCode.LOGIN_REQUIRED) }
    }

    private companion object {
        const val DAY = 24 * 60 * 60L

        @Container
        val redis: GenericContainer<*> = GenericContainer("redis:8").withExposedPorts(6379)
    }
}
