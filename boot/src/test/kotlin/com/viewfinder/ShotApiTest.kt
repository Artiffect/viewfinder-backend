package com.viewfinder

import com.viewfinder.common.RsData
import com.viewfinder.common.image.ImageStore
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.HttpMethod
import org.springframework.http.HttpMethod.DELETE
import org.springframework.http.HttpMethod.GET
import org.springframework.http.HttpMethod.PUT
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.client.RestTestClient
import java.util.concurrent.Executors

private const val EMPTY = """{"isPublic": false, "unedited": false}"""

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

    @BeforeEach
    fun urls() {
        `when`(store.url(anyString() ?: "")).thenAnswer { "https://photo.test/" + it.getArgument(0) }
    }

    @Test
    fun `모든 값을 적은 기록을 저장한다`() {
        val login = login()
        val image = addImage(login.memberId)
        val before = addImage(login.memberId)

        val id = save(login, full(image, before)).expectStatus().isOk.data()["id"]

        val row =
            db
                .sql("select * from shot.shot where id = :id")
                .param("id", id)
                .query()
                .singleRow()
        assertThat(row)
            .containsEntry("member_id", login.memberId)
            .containsEntry("is_public", true)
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

    @Test
    fun `동시에 저장해도 하루 20개를 넘지 않는다`() {
        val login = login()
        repeat(19) { addShot(login.memberId, createdAt = "now()") }
        val bodies = List(5) { """{"imageId": ${addImage(login.memberId)}}""" }

        val codes =
            Executors.newVirtualThreadPerTaskExecutor().use { threads ->
                bodies.map { threads.submit<Int> { save(login, it).returnResult().status.value() } }.map { it.get() }
            }

        assertThat(codes).containsExactlyInAnyOrder(200, 429, 429, 429, 429)
    }

    @Test
    fun `저장한 기록을 그대로 불러온다`() {
        val login = login()
        val image = addImage(login.memberId)
        val id = save(login, full(image, addImage(login.memberId))).data()["id"]

        val shot = send(GET, id, login).expectStatus().isOk.data()

        assertThat((shot["image"] as Map<*, *>)["viewUrl"] as String).endsWith("/view.jpg")
        assertThat(shot["beforeImage"]).isNotNull()
        assertThat(shot).containsEntry("content", "한강 노을").containsEntry("isPublic", true)
        assertThat(shot["situations"] as List<*>).containsExactlyInAnyOrder("SUNRISE_SUNSET", "WATER")
        val shooting = shot["shooting"] as Map<*, *>
        assertThat(shooting["takenDate"] to shooting["takenTime"]).isEqualTo("2026-12-20" to "17:10:00")
        assertThat(shot["location"]).isEqualTo(mapOf("latitude" to 37.5, "longitude" to 127.0))
        val edit = shot["edit"] as Map<*, *>
        assertThat(edit["app"] to edit["exposure"]).isEqualTo("라이트룸" to 0.5)
    }

    @Test
    fun `비워 둔 묶음은 없는 것으로 불러온다`() {
        val login = login()
        val id = save(login, """{"imageId": ${addImage(login.memberId)}}""").data()["id"]

        val shot = send(GET, id, login).data()

        assertThat(listOf("beforeImage", "shooting", "location", "edit").map { shot[it] }).containsOnlyNulls()
    }

    @Test
    fun `공개 기록은 로그인하지 않아도 모두 볼 수 있다`() {
        val owner = login()
        val id = save(owner, full(addImage(owner.memberId), addImage(owner.memberId))).data()["id"]

        val shot = send(GET, id, null).expectStatus().isOk.data()

        assertThat(shot["location"]).isEqualTo(mapOf("latitude" to 37.5, "longitude" to 127.0))
        assertThat((shot["author"] as Map<*, *>)["id"]).isEqualTo(owner.memberId.toInt())
        assertThat(shot["isMine"]).isEqualTo(false)
        assertThat(send(GET, id, login()).data()["isMine"]).isEqualTo(false)
        assertThat(send(GET, id, owner).data()["isMine"]).isEqualTo(true)
    }

    @Test
    fun `남의 비공개 기록은 없는 기록과 똑같이 답한다`() {
        val owner = login()
        val id = save(owner, full(addImage(owner.memberId), addImage(owner.memberId))).data()["id"]
        send(PUT, id, owner, EMPTY).expectStatus().isOk

        listOf(send(GET, id, null), send(GET, id, login()), send(GET, Long.MAX_VALUE, null)).forEach {
            it.expectStatus().isNotFound.expectCode("SHOT_NOT_FOUND")
        }
        send(GET, id, owner).expectStatus().isOk
    }

    @Test
    fun `공개 기록이어도 남은 고치거나 지울 수 없다`() {
        val owner = login()
        val id = save(owner, full(addImage(owner.memberId), addImage(owner.memberId))).data()["id"]
        val other = login()

        listOf(send(PUT, id, other, EMPTY), send(DELETE, id, other)).forEach {
            it.expectStatus().isNotFound.expectCode("SHOT_NOT_FOUND")
        }
        listOf(send(PUT, id, null, EMPTY), send(DELETE, id, null)).forEach { it.expectStatus().isUnauthorized }
        assertThat(send(GET, id, owner).data()).containsEntry("content", "한강 노을")
    }

    @Test
    fun `수정하면 보낸 값으로 바뀌고 빠진 값은 지워진다`() {
        val login = login()
        val before = addImage(login.memberId)
        val id = save(login, full(addImage(login.memberId), before)).data()["id"]
        val newBefore = addImage(login.memberId)

        send(PUT, id, login, """{"beforeImageId": $newBefore, "content": "고침", "isPublic": false, "unedited": true}""").expectStatus().isOk

        val shot = send(GET, id, login).data()
        assertThat(shot).containsEntry("content", "고침").containsEntry("isPublic", false).containsEntry("location", null)
        assertThat(shot["situations"] as List<*>).isEmpty()
        assertThat((shot["beforeImage"] as Map<*, *>)["id"]).isEqualTo(newBefore.toInt())
        assertThat(deletedImages(login.memberId)).containsExactly(before)
    }

    @Test
    fun `수정할 때 공개 여부가 빠지면 거절하고, 틀린 값이면 그대로 둔다`() {
        val login = login()
        val id = save(login, full(addImage(login.memberId), addImage(login.memberId))).data()["id"]

        send(PUT, id, login, """{"unedited": false}""").expectStatus().isBadRequest
        send(PUT, id, login, """{"isPublic": false, "unedited": false, "location": {"latitude": 91, "longitude": 0}}""")
            .expectStatus()
            .isBadRequest
            .expectCode("SHOT_LOCATION_INVALID")

        assertThat(send(GET, id, login).data()).containsEntry("isPublic", true).containsEntry("content", "한강 노을")
        assertThat(deletedImages(login.memberId)).isEmpty()
    }

    @Test
    fun `지우면 기록과 사진 두 장이 모두 없어진다`() {
        val login = login()
        val image = addImage(login.memberId)
        val before = addImage(login.memberId)
        val id = save(login, full(image, before)).data()["id"]

        send(DELETE, id, login).expectStatus().isOk

        send(GET, id, login).expectStatus().isNotFound
        assertThat(deletedImages(login.memberId)).containsExactly(image, before)
        verify(store, times(6)).delete(anyString() ?: "")
    }

    @Test
    fun `내 지도에는 위치가 있는 내 기록만 나온다`() {
        val login = login()
        val open = save(login, full(addImage(login.memberId), addImage(login.memberId))).data()["id"]
        val hidden =
            save(login, """{"imageId": ${addImage(login.memberId)}, "location": {"latitude": 35.1, "longitude": 129.1}}""").data()["id"]
        save(login, """{"imageId": ${addImage(login.memberId)}}""").expectStatus().isOk
        val other = login()
        save(other, full(addImage(other.memberId), addImage(other.memberId))).expectStatus().isOk

        val shots =
            send(GET, "map", login)
                .expectStatus()
                .isOk
                .expectBody(object : ParameterizedTypeReference<RsData<List<Map<String, Any?>>>>() {})
                .returnResult()
                .responseBody!!
                .data

        assertThat(shots.map { it["id"] to it["isPublic"] }).containsExactlyInAnyOrder(open to true, hidden to false)
        val shot = shots.single { it["id"] == open }
        assertThat(shot["situations"] as List<*>).containsExactlyInAnyOrder("SUNRISE_SUNSET", "WATER")
        assertThat(shot)
            .containsEntry("latitude", 37.5)
            .containsEntry("longitude", 127.0)
            .containsEntry("focalLength", 6.9)
            .containsEntry("aperture", 1.8)
            .containsEntry("takenDate", "2026-12-20")
    }

    @Test
    fun `로그인하지 않으면 내 지도를 볼 수 없다`() {
        send(GET, "map", null).expectStatus().isUnauthorized.expectCode("LOGIN_REQUIRED")
    }

    @Test
    fun `피드에는 공개 기록만 최신순으로, 좌표 없이 나온다`() {
        val login = login()
        val old = save(login, full(addImage(login.memberId), addImage(login.memberId))).data()["id"]
        val new = save(login, """{"imageId": ${addImage(login.memberId)}, "isPublic": true}""").data()["id"]
        save(login, """{"imageId": ${addImage(login.memberId)}}""").expectStatus().isOk

        val shots = feed("", login).first.take(2)

        assertThat(shots.map { it["id"] }).containsExactly(new, old)
        assertThat(shots.map { it["hasLocation"] to it["hasBeforeImage"] }).containsExactly(false to false, true to true)
        assertThat(shots[1]).containsEntry("content", "한강 노을").doesNotContainKey("location")
        assertThat((shots[1]["author"] as Map<*, *>)["id"]).isEqualTo(login.memberId.toInt())
    }

    @Test
    fun `피드는 10개씩 이어지고, 보는 중에 새 기록이 올라와도 겹치지 않는다`() {
        val login = login()
        val add = { save(login, """{"imageId": ${addImage(login.memberId)}, "isPublic": true, "situations": ["PLANT"]}""").data()["id"] }
        val ids = List(11) { add() }.reversed()

        val (first, next) = feed("?situation=PLANT")
        add()
        val (second, end) = feed("?situation=PLANT&beforeId=$next")

        assertThat(first.map { it["id"] }).isEqualTo(ids.take(10))
        assertThat(second.map { it["id"] }).isEqualTo(ids.drop(10))
        assertThat(end).isNull()
        assertThat(feed("?situation=PLANT&beforeId=${ids[0]}").second).describedAs("딱 10개 남으면 다음은 없다").isNull()
    }

    @Test
    fun `상황이 여러 개인 기록은 그중 어느 것으로 골라도 나온다`() {
        val login = login()
        val id =
            save(
                login,
                """{"imageId": ${addImage(login.memberId)}, "isPublic": true, "situations": ["FOOD", "INDOOR"]}""",
            ).data()["id"]

        val found = listOf("FOOD", "INDOOR", "ANIMAL").filter { situation -> feed("?situation=$situation").first.any { it["id"] == id } }

        assertThat(found).containsExactly("FOOD", "INDOOR")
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

    private fun full(
        image: Long,
        before: Long,
    ) = """
        {"imageId": $image, "beforeImageId": $before, "content": "한강 노을", "isPublic": true,
         "shooting": {"takenDate": "2026-12-20", "takenTime": "17:10:00", "camera": "iPhone 14 Pro Max",
                      "focalLength": 6.9, "focalLength35mm": 24, "aperture": 1.8,
                      "whiteBalance": "AUTO"},
         "situations": ["SUNRISE_SUNSET", "WATER"],
         "location": {"latitude": 37.5, "longitude": 127.0},
         "edit": {"app": "라이트룸", "exposure": 0.5, "memo": "하늘만 어둡게"}}
        """

    private fun send(
        method: HttpMethod,
        id: Any?,
        login: Login?,
        json: String = "",
    ): RestTestClient.ResponseSpec =
        client
            .method(method)
            .uri("/api/shots/$id")
            .headers { headers -> login?.let { headers.setBearerAuth(it.token) } }
            .contentType(APPLICATION_JSON)
            .body(json)
            .exchange()

    @Suppress("UNCHECKED_CAST")
    private fun feed(
        query: String,
        login: Login? = null,
    ): Pair<List<Map<String, Any?>>, Any?> {
        val data =
            client
                .get()
                .uri("/api/shots$query")
                .headers { headers -> login?.let { headers.setBearerAuth(it.token) } }
                .exchange()
                .expectStatus()
                .isOk
                .data()
        return data["shots"] as List<Map<String, Any?>> to data["nextBeforeId"]
    }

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

    private fun usedImages(memberId: Long) = images(memberId, "used_at")

    private fun deletedImages(memberId: Long) = images(memberId, "deleted_at")

    private fun images(
        memberId: Long,
        marked: String,
    ) = db
        .sql("select id from common.image where member_id = :memberId and $marked is not null order by id")
        .param("memberId", memberId)
        .query(Long::class.java)
        .list()

    private fun RestTestClient.ResponseSpec.data() =
        expectBody(object : ParameterizedTypeReference<RsData<Map<String, Any?>>>() {}).returnResult().responseBody!!.data

    private fun RestTestClient.ResponseSpec.expectCode(code: String) {
        expectBody().jsonPath("$.code").isEqualTo(code)
    }
}
