package com.viewfinder.member.app

import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.stereotype.Component
import java.time.Duration
import java.time.Instant

@Component
internal class AccessTokenSupport(
    private val encoder: JwtEncoder,
) {
    fun issue(
        memberId: Long,
        now: Instant = Instant.now(),
    ): String {
        val claims =
            JwtClaimsSet
                .builder()
                .subject(memberId.toString())
                .issuedAt(now)
                .expiresAt(now + Duration.ofMinutes(10))
                .build()
        return encoder.encode(JwtEncoderParameters.from(claims)).tokenValue
    }
}
