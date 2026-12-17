package com.viewfinder.member.outbound

import com.viewfinder.member.domain.RefreshToken
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.core.script.RedisScript
import org.springframework.stereotype.Component
import java.time.Duration
import java.time.Instant

@Component
internal class LoginStore(
    private val redis: StringRedisTemplate,
) {
    fun save(
        token: RefreshToken,
        memberId: Long,
    ) {
        redis.execute(
            SAVE,
            listOf(redisKey(token)),
            "$memberId",
            RefreshToken.randomText(32),
            token.hash(),
            "${VALID_FOR.toMillis()}",
        )
    }

    fun find(token: RefreshToken): Login? {
        val login = redis.opsForHash<String, String>().entries(redisKey(token))
        return Login(login["memberId"]?.toLong() ?: return null, login.getValue("key"))
    }

    fun rotate(
        token: RefreshToken,
        next: RefreshToken,
        now: Instant,
    ): Rotation {
        val result =
            redis.execute(
                ROTATE,
                listOf(redisKey(token)),
                token.hash(),
                next.hash(),
                "${now.toEpochMilli()}",
                "${GRACE.toMillis()}",
                "${VALID_FOR.toMillis()}",
            )
        return Rotation.valueOf(result)
    }

    fun delete(token: RefreshToken) {
        redis.delete(redisKey(token))
    }

    private fun redisKey(token: RefreshToken) = "member:login:${token.loginId}"

    private companion object {
        val VALID_FOR: Duration = Duration.ofDays(14)
        val GRACE: Duration = Duration.ofSeconds(10)

        // 저장과 만료 설정 사이에 서버가 꺼지면 지워지지 않는 로그인이 남아서 한 번에 처리한다
        val SAVE: RedisScript<Long> =
            RedisScript.of(
                """
                redis.call('HSET', KEYS[1], 'memberId', ARGV[1], 'key', ARGV[2], 'hash', ARGV[3])
                return redis.call('PEXPIRE', KEYS[1], ARGV[4])
                """.trimIndent(),
                Long::class.javaObjectType,
            )

        // 확인과 교체 사이에 다른 요청이 끼어들면 로그아웃한 기기가 되살아날 수 있어 한 번에 처리한다
        val ROTATE: RedisScript<String> =
            RedisScript.of(
                """
                local login = redis.call('HMGET', KEYS[1], 'hash', 'previous', 'rotatedAt')
                if not login[1] then return 'GONE' end
                if login[1] == ARGV[1] then
                    redis.call('HSET', KEYS[1], 'hash', ARGV[2], 'previous', ARGV[1], 'rotatedAt', ARGV[3])
                    redis.call('PEXPIRE', KEYS[1], ARGV[5])
                    return 'OK'
                end
                if login[2] == ARGV[1] and ARGV[3] - login[3] <= tonumber(ARGV[4]) then return 'OK' end
                redis.call('DEL', KEYS[1])
                return 'REUSED'
                """.trimIndent(),
                String::class.java,
            )
    }
}

internal class Login(
    val memberId: Long,
    val key: String,
)

internal enum class Rotation { OK, GONE, REUSED }
