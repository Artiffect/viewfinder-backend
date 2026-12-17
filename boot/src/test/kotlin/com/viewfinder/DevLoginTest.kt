package com.viewfinder

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.web.servlet.client.RestTestClient

@Import(TestDatabase::class)
@SpringBootTest(webEnvironment = RANDOM_PORT, properties = ["viewfinder.dev=true"])
class DevLoginTest(
    @LocalServerPort port: Int,
) {
    private val client = RestTestClient.bindToServer().baseUrl("http://localhost:$port").build()

    @Test
    fun `일반 A는 다시 로그인해도 같은 회원이다`() {
        val first = me(login("A"))
        val second = me(login("A"))

        assertThat(first).containsEntry("nickname", "일반 A").containsEntry("role", "USER")
        assertThat(second).isEqualTo(first)
    }

    @Test
    fun `새 유저는 로그인할 때마다 닉네임 없는 새 회원이다`() {
        val first = me(login("NEW"))
        val second = me(login("NEW"))

        assertThat(first).containsEntry("nickname", null)
        assertThat(second["id"]).isNotEqualTo(first["id"])
    }

    @Test
    fun `없는 계정이면 400이다`() {
        post("""{"account":"C"}""").expectStatus().isBadRequest
    }

    @Test
    fun `토큰이 없으면 내 정보를 볼 수 없다`() {
        client
            .get()
            .uri("/api/members/me")
            .exchange()
            .expectStatus()
            .isUnauthorized
    }

    private fun post(body: String) =
        client
            .post()
            .uri("/api/dev/login")
            .contentType(APPLICATION_JSON)
            .body(body)
            .exchange()

    private fun login(account: String) = post("""{"account":"$account"}""").expectStatus().isOk.json()["accessToken"] as String

    private fun me(token: String) =
        client
            .get()
            .uri("/api/members/me")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isOk
            .json()

    private fun RestTestClient.ResponseSpec.json() =
        expectBody(object : ParameterizedTypeReference<Map<String, Any?>>() {}).returnResult().responseBody!!
}
