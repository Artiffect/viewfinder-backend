package com.viewfinder.member.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

// data class로 만들면 로그에 토큰이 그대로 찍힐 수 있다
internal class RefreshToken private constructor(
    val value: String,
) {
    val loginId = value.substringBefore('.')

    fun hash(): String = encode(MessageDigest.getInstance("SHA-256").digest(value.toByteArray()))

    // 같은 토큰이 두 번 와도 같은 새 토큰이 나와서, 새 토큰의 원본을 저장하지 않아도 된다
    fun next(loginKey: String): RefreshToken {
        val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(loginKey.toByteArray(), algorithm)) }
        return RefreshToken("$loginId.${encode(mac.doFinal(value.toByteArray()))}")
    }

    companion object {
        private val FORMAT = Regex("[A-Za-z0-9_-]{22}\\.[A-Za-z0-9_-]{43}")
        private val random = SecureRandom()

        fun create(): RefreshToken = RefreshToken("${randomText(16)}.${randomText(32)}")

        fun parse(value: String): RefreshToken? = if (FORMAT.matches(value)) RefreshToken(value) else null

        fun randomText(bytes: Int): String = encode(ByteArray(bytes).also(random::nextBytes))

        private fun encode(bytes: ByteArray) = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}
