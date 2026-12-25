package com.viewfinder

import com.viewfinder.common.RsData
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.core.ParameterizedTypeReference
import org.springframework.core.io.ByteArrayResource
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.http.MediaType.MULTIPART_FORM_DATA
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.client.RestTestClient
import org.springframework.util.LinkedMultiValueMap
import java.io.File

@Import(TestDatabase::class, MemoryImageStore::class)
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = RANDOM_PORT)
class ImageUploadTest(
    @LocalServerPort port: Int,
    @Autowired private val store: MemoryImageStore,
    @Autowired private val db: JdbcClient,
) {
    private val client = RestTestClient.bindToServer().baseUrl("http://localhost:$port").build()
    private val photo = File("../common/src/test/resources/image/exif.jpg").readBytes()

    @BeforeEach
    fun clear() {
        store.files.clear()
        store.failOn = null
        db.sql("delete from common.image").update()
    }

    @Test
    fun `사진을 올리면 읽은 값을 돌려주고, 저장한 파일에는 남기지 않는다`() {
        val image = upload(photo).expectStatus().isOk.data()

        val info = image["info"] as Map<*, *>
        assertThat(info["camera"]).isEqualTo("iPhone 14 Pro Max")
        assertThat((info["location"] as Map<*, *>)["latitude"] as Double).isNegative()
        // 방향 번호가 6이라 가로 8, 세로 6인 사진이 세워진다
        assertThat(image["width"] to image["height"]).isEqualTo(6 to 8)
        assertThat(listOf("thumbnailUrl", "viewUrl", "zoomUrl").map { (image[it] as String).removePrefix("https://photos.test/") })
            .containsExactlyInAnyOrderElementsOf(store.files.keys)
        store.files.values.forEach { assertThat(String(it, Charsets.ISO_8859_1)).doesNotContain("Exif", "iPhone") }
    }

    @Test
    fun `로그인하지 않으면 올릴 수 없다`() {
        upload(photo, token = null).expectStatus().isUnauthorized.expectCode("LOGIN_REQUIRED")
    }

    @Test
    fun `JPEG가 아니면 거절한다`() {
        upload("사진 아님".toByteArray()).expectStatus().isEqualTo(415).expectCode("IMAGE_NOT_JPEG")
    }

    @Test
    fun `50MB를 넘으면 거절한다`() {
        upload(ByteArray(50 * 1024 * 1024 + 1)).expectStatus().isEqualTo(413).expectCode("IMAGE_TOO_LARGE")
    }

    @Test
    fun `하루 40장까지 올리고, 어제 올린 사진은 세지 않는다`() {
        val login = login()
        addImages(login.memberId, count = 39)
        addImages(login.memberId, count = 1, createdAt = "now() - interval '1 day'")

        upload(photo, login.token).expectStatus().isOk
        upload(photo, login.token).expectStatus().isEqualTo(429).expectCode("IMAGE_DAILY_LIMIT")
    }

    @Test
    fun `저장량 한도를 넘으면 막는다`() {
        addImages(memberId = 0, count = 1, size = 1024L * 1024 * 1024)

        upload(photo).expectStatus().isEqualTo(503).expectCode("IMAGE_STORAGE_FULL")
        assertThat(store.files).isEmpty()
    }

    @Test
    fun `저장하다 실패하면 파일과 기록을 남기지 않는다`() {
        store.failOn = "thumbnail.jpg"

        upload(photo).expectStatus().isEqualTo(503).expectCode("SERVICE_UNAVAILABLE")
        assertThat(store.files).isEmpty()
        assertThat(db.sql("select count(*) from common.image").query(Long::class.java).single()).isZero()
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

    private fun upload(
        bytes: ByteArray,
        token: String? = login().token,
    ): RestTestClient.ResponseSpec {
        val file =
            object : ByteArrayResource(bytes) {
                override fun getFilename() = "photo.jpg"
            }
        return client
            .post()
            .uri("/api/images")
            .headers { headers -> token?.let(headers::setBearerAuth) }
            .contentType(MULTIPART_FORM_DATA)
            .body(LinkedMultiValueMap<String, Any>().apply { add("photo", file) })
            .exchange()
    }

    private fun addImages(
        memberId: Long,
        count: Int,
        size: Long = 1,
        createdAt: String = "now()",
    ) {
        db
            .sql(
                """
                insert into common.image (member_id, file_name, size_bytes, width, height, created_at)
                select :memberId, gen_random_uuid()::text, :size, 1, 1, $createdAt from generate_series(1, :count)
                """,
            ).param("memberId", memberId)
            .param("size", size)
            .param("count", count)
            .update()
    }

    private fun RestTestClient.ResponseSpec.data() =
        expectBody(object : ParameterizedTypeReference<RsData<Map<String, Any?>>>() {}).returnResult().responseBody!!.data

    private fun RestTestClient.ResponseSpec.expectCode(code: String) {
        expectBody().jsonPath("$.code").isEqualTo(code)
    }
}
