package com.viewfinder.member.app

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.io.Resource
import org.springframework.security.converter.RsaKeyConverters
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtTimestampValidator
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPrivateCrtKey
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.RSAPublicKeySpec
import java.time.Duration

@Configuration
internal class TokenConfig {
    @Bean
    fun tokenKeys(
        @Value("\${viewfinder.auth.private-key:#{null}}") file: Resource?,
        @Value("\${viewfinder.dev:false}") dev: Boolean,
    ): KeyPair {
        if (file != null) {
            val privateKey = file.inputStream.use { RsaKeyConverters.pkcs8().convert(it) } as RSAPrivateCrtKey
            val publicKey = RSAPublicKeySpec(privateKey.modulus, privateKey.publicExponent)
            return KeyPair(KeyFactory.getInstance("RSA").generatePublic(publicKey), privateKey)
        }
        check(dev) { "토큰 서명 키가 없습니다. viewfinder.auth.private-key에 키 파일 위치를 넣으세요" }
        return KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    }

    @Bean
    fun jwtEncoder(keys: KeyPair): JwtEncoder =
        NimbusJwtEncoder.withKeyPair(keys.public as RSAPublicKey, keys.private as RSAPrivateKey).build()

    @Bean
    fun jwtDecoder(keys: KeyPair): JwtDecoder =
        NimbusJwtDecoder.withPublicKey(keys.public as RSAPublicKey).build().apply {
            // 기본값은 만료 뒤 1분을 더 봐줘서, 10분만 두는 차단 목록보다 토큰이 오래 산다
            setJwtValidator(JwtValidators.createDefaultWithValidators(JwtTimestampValidator(Duration.ZERO)))
        }
}
