package com.viewfinder

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.client.RestTestClient
import java.security.KeyPairGenerator
import java.util.Base64

@Import(TestDatabase::class)
@ActiveProfiles("prod")
@SpringBootTest(webEnvironment = RANDOM_PORT)
class ProductionTest(
    @LocalServerPort private val port: Int,
) {
    @Test
    fun `운영 설정에는 개발용 로그인 주소가 없다`() {
        RestTestClient
            .bindToServer()
            .baseUrl("http://localhost:$port")
            .build()
            .post()
            .uri("/api/dev/login")
            .contentType(APPLICATION_JSON)
            .body("""{"account":"ADMIN"}""")
            .exchange()
            .expectStatus()
            .isNotFound
    }

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun privateKey(registry: DynamicPropertyRegistry) {
            val key =
                KeyPairGenerator
                    .getInstance("RSA")
                    .generateKeyPair()
                    .private.encoded
            val pem = "-----BEGIN PRIVATE KEY-----\n${Base64.getMimeEncoder().encodeToString(key)}\n-----END PRIVATE KEY-----"
            registry.add("JWT_PRIVATE_KEY") { "base64:" + Base64.getEncoder().encodeToString(pem.toByteArray()) }
        }
    }
}
