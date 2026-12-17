package com.viewfinder

import com.viewfinder.common.RsData
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.client.RestTestClient
import org.testcontainers.containers.GenericContainer

@Import(TestDatabase::class)
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = RANDOM_PORT)
class LoginTest(
    @LocalServerPort port: Int,
    @Autowired private val redis: GenericContainer<*>,
) {
    private val client = RestTestClient.bindToServer().baseUrl("http://localhost:$port").build()

    @Test
    fun `일반 A는 다시 로그인해도 같은 회원이다`() {
        val first = me(login("A").access)
        val second = me(login("A").access)

        assertThat(first).containsEntry("nickname", "일반 A").containsEntry("role", "USER")
        assertThat(second).isEqualTo(first)
    }

    @Test
    fun `새 유저는 로그인할 때마다 닉네임 없는 새 회원이다`() {
        val first = me(login("NEW").access)
        val second = me(login("NEW").access)

        assertThat(first).containsEntry("nickname", null)
        assertThat(second["id"]).isNotEqualTo(first["id"])
    }

    @Test
    fun `없는 계정이면 400이다`() {
        post("/api/dev/login", """{"account":"C"}""").expectStatus().isBadRequest.expectCode("BAD_REQUEST")
    }

    @Test
    fun `토큰이 없으면 내 정보를 볼 수 없다`() {
        client
            .get()
            .uri("/api/members/me")
            .exchange()
            .expectStatus()
            .isUnauthorized
            .expectCode("LOGIN_REQUIRED")
    }

    @Test
    fun `재발급한 토큰으로 내 정보를 보고, 로그아웃하면 재발급할 수 없다`() {
        val login = login("A")
        val refreshed = refresh(login.refresh).expectStatus().isOk.tokens()

        assertThat(me(refreshed.access)).isEqualTo(me(login.access))

        post("/api/auth/logout", refreshed.refresh.asBody()).expectStatus().isOk
        refresh(refreshed.refresh).expectStatus().isUnauthorized.expectCode("LOGIN_REQUIRED")
    }

    @Test
    fun `못 쓰는 접근 토큰이 같이 와도 재발급된다`() {
        val login = login("A")

        client
            .post()
            .uri("/api/auth/refresh")
            .header("Authorization", "Bearer expired")
            .contentType(APPLICATION_JSON)
            .body(login.refresh.asBody())
            .exchange()
            .expectStatus()
            .isOk
    }

    @Test
    fun `Redis가 멈추면 재발급만 503이고, 돌아오면 로그인이 유지된다`() {
        val login = login("A")

        redis.dockerClient.pauseContainerCmd(redis.containerId).exec()
        try {
            refresh(login.refresh).expectStatus().isEqualTo(503).expectCode("SERVICE_UNAVAILABLE")
            me(login.access)
        } finally {
            redis.dockerClient.unpauseContainerCmd(redis.containerId).exec()
        }

        refresh(login.refresh).expectStatus().isOk
    }

    private class Login(
        val access: String,
        val refresh: String,
    )

    private fun login(account: String) = post("/api/dev/login", """{"account":"$account"}""").expectStatus().isOk.tokens()

    private fun refresh(token: String) = post("/api/auth/refresh", token.asBody())

    private fun String.asBody() = """{"refreshToken":"$this"}"""

    private fun post(
        uri: String,
        body: String,
    ) = client
        .post()
        .uri(uri)
        .contentType(APPLICATION_JSON)
        .body(body)
        .exchange()

    private fun me(token: String) =
        client
            .get()
            .uri("/api/members/me")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isOk
            .data()

    private fun RestTestClient.ResponseSpec.tokens() = data().let { Login(it["accessToken"] as String, it["refreshToken"] as String) }

    private fun RestTestClient.ResponseSpec.data() =
        expectBody(object : ParameterizedTypeReference<RsData<Map<String, Any?>>>() {}).returnResult().responseBody!!.data

    private fun RestTestClient.ResponseSpec.expectCode(code: String) {
        expectBody().jsonPath("$.code").isEqualTo(code)
    }
}
