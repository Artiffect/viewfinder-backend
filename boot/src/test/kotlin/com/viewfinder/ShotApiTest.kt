package com.viewfinder

import com.viewfinder.common.RsData
import com.viewfinder.common.image.ImageStore
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.client.RestTestClient

@Import(TestDatabase::class)
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = RANDOM_PORT)
class ShotApiTest(
    @LocalServerPort port: Int,
    @Autowired private val db: JdbcClient,
) {
    // 파일을 진짜로 저장하고 지우는 것은 ImageUploadTest가 본다
    @MockitoBean
    private lateinit var store: ImageStore

    private val client = RestTestClient.bindToServer().baseUrl("http://localhost:$port").build()

    @Test
    fun `모든 값을 적은 기록을 저장한다`() {
        val login = login()
        val image = addImage(login.memberId)
        val before = addImage(login.memberId)

        val id =
            save(
                login,
                """
                {"imageId": $image, "beforeImageId": $before, "content": "한강 노을", "isPublic": true,
                 "shooting": {"takenDate": "2026-12-20", "takenTime": "17:10:00", "camera": "iPhone 14 Pro Max",
                              "whiteBalance": "AUTO", "situation": "SUNRISE_SUNSET"},
                 "location": {"latitude": 37.5, "longitude": 127.0},
                 "edit": {"app": "라이트룸", "exposure": 0.5, "memo": "하늘만 어둡게"}}
                """,
            ).expectStatus().isOk.data()["id"]

        val row =
            db
                .sql("select * from shot.shot where id = :id")
                .param("id", id)
                .query()
                .singleRow()
        assertThat(row)
            .containsEntry("member_id", login.memberId)
            .containsEntry("is_public", true)
            .containsEntry("situation", "SUNRISE_SUNSET")
            .containsEntry("latitude", 37.5)
            .containsEntry("edit_exposure", 0.5)
        assertThat(row["taken_date"].toString() + " " + row["taken_time"]).isEqualTo("2026-12-20 17:10:00")
        assertThat(usedImages(login.memberId)).containsExactly(image, before)
    }

    @Test
    fun `사진만 있으면 비공개로 저장한다`() {
        val login = login()

        val id = save(login, """{"imageId": ${addImage(login.memberId)}}""").expectStatus().isOk.data()["id"]

        val row =
            db
                .sql("select * from shot.shot where id = :id")
                .param("id", id)
                .query()
                .singleRow()
        assertThat(row).containsEntry("is_public", false).containsEntry("latitude", null)
    }

    @Test
    fun `로그인하지 않으면 저장할 수 없다`() {
        save(null, """{"imageId": 1}""").expectStatus().isUnauthorized.expectCode("LOGIN_REQUIRED")
    }

    @Test
    fun `남의 사진으로는 저장할 수 없다`() {
        val login = login()
        val others = addImage(login().memberId)

        save(login, """{"imageId": $others}""").expectStatus().isNotFound.expectCode("IMAGE_NOT_FOUND")
    }

    @Test
    fun `저장하지 못하면 사진을 다시 쓸 수 있다`() {
        val login = login()
        val image = addImage(login.memberId)

        save(login, """{"imageId": $image, "beforeImageId": $image}""").expectStatus().isNotFound.expectCode("IMAGE_NOT_FOUND")

        assertThat(usedImages(login.memberId)).isEmpty()
        save(login, """{"imageId": $image}""").expectStatus().isOk
    }

    @Test
    fun `규칙에 어긋나면 이유를 알려 준다`() {
        val login = login()

        save(login, """{"imageId": 1, "location": {"latitude": 91, "longitude": 0}}""")
            .expectStatus()
            .isBadRequest
            .expectCode("SHOT_LOCATION_INVALID")
        save(login, """{"imageId": 1, "location": {"latitude": 37.5}}""").expectStatus().isBadRequest.expectCode("BAD_REQUEST")
    }

    @Test
    fun `하루 20개까지 저장한다`() {
        val login = login()
        val midnight = "date_trunc('day', now(), 'Asia/Seoul')"
        repeat(19) { addShot(login.memberId, createdAt = midnight) }
        addShot(login.memberId, createdAt = "$midnight - interval '1 second'")

        save(login, """{"imageId": ${addImage(login.memberId)}}""").expectStatus().isOk
        save(login, """{"imageId": ${addImage(login.memberId)}}""").expectStatus().isEqualTo(429).expectCode("SHOT_DAILY_LIMIT")
    }

    private class Login(
        val memberId: Long,
        val token: String,
    )

    private fun login(): Login {
        val token =
            client
                .post()
                .uri("/api/dev/login")
                .contentType(APPLICATION_JSON)
                .body("""{"account":"NEW"}""")
                .exchange()
                .data()["accessToken"] as String
        val me =
            client
                .get()
                .uri("/api/members/me")
                .header("Authorization", "Bearer $token")
                .exchange()
                .data()
        return Login((me["id"] as Number).toLong(), token)
    }

    private fun save(
        login: Login?,
        json: String,
    ): RestTestClient.ResponseSpec =
        client
            .post()
            .uri("/api/shots")
            .headers { headers -> login?.let { headers.setBearerAuth(it.token) } }
            .contentType(APPLICATION_JSON)
            .body(json)
            .exchange()

    private fun addImage(memberId: Long): Long =
        db
            .sql(
                """
                insert into common.image (member_id, file_name, size_bytes, width, height, created_at)
                values (:memberId, gen_random_uuid()::text, 1, 1, 1, now()) returning id
                """,
            ).param("memberId", memberId)
            .query(Long::class.java)
            .single()

    private fun addShot(
        memberId: Long,
        createdAt: String,
    ) {
        db
            .sql(
                """
                insert into shot.shot (member_id, image_id, is_public, unedited, created_at, updated_at)
                values (:memberId, :imageId, false, false, $createdAt, now())
                """,
            ).param("memberId", memberId)
            .param("imageId", addImage(memberId))
            .update()
    }

    private fun usedImages(memberId: Long) =
        db
            .sql("select id from common.image where member_id = :memberId and used_at is not null order by id")
            .param("memberId", memberId)
            .query(Long::class.java)
            .list()

    private fun RestTestClient.ResponseSpec.data() =
        expectBody(object : ParameterizedTypeReference<RsData<Map<String, Any?>>>() {}).returnResult().responseBody!!.data

    private fun RestTestClient.ResponseSpec.expectCode(code: String) {
        expectBody().jsonPath("$.code").isEqualTo(code)
    }
}
