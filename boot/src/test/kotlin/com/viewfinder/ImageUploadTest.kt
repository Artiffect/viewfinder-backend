package com.viewfinder

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import com.viewfinder.common.RsData
import com.viewfinder.common.image.ImageService
import com.viewfinder.common.image.ImageStore
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.endsWith
import org.mockito.Mockito.doCallRealMethod
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mockingDetails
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
import org.springframework.scheduling.config.ScheduledTaskHolder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import org.springframework.test.web.servlet.client.RestTestClient
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.util.LinkedMultiValueMap
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.HttpResponse.BodyHandlers
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

@Import(TestDatabase::class)
@Testcontainers
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = RANDOM_PORT)
class ImageUploadTest(
    @LocalServerPort port: Int,
    @Autowired private val db: JdbcClient,
    @Autowired private val scheduled: ScheduledTaskHolder,
    @Autowired private val images: ImageService,
    @Autowired private val transaction: TransactionTemplate,
) {
    // 평소에는 진짜 RustFS에 저장하고, 필요한 테스트에서만 일부러 실패시킨다
    @MockitoSpyBean
    private lateinit var store: ImageStore

    private val client = RestTestClient.bindToServer().baseUrl("http://localhost:$port").build()
    private val photo = File("../common/src/test/resources/image/exif.jpg").readBytes()

    @BeforeEach
    fun clear() {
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

        val urls = listOf("thumbnailUrl", "viewUrl", "zoomUrl").map { image[it] as String }
        assertThat(urls.map { it.substringBefore("?").substringAfterLast("/") })
            .containsExactly("thumbnail.jpg", "view.jpg", "zoom.jpg")
        urls.forEach {
            val saved = open(it)
            assertThat(saved.statusCode()).isEqualTo(200)
            assertThat(ImageIO.read(saved.body().inputStream())).isNotNull()
            assertThat(String(saved.body(), Charsets.ISO_8859_1)).doesNotContain("Exif", "iPhone")
            assertThat(open(it.substringBefore("?")).statusCode()).describedAs("서명 없는 주소").isEqualTo(403)
        }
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
        val midnight = "date_trunc('day', now(), 'Asia/Seoul')"
        addImages(login.memberId, count = 39, createdAt = midnight)
        addImages(login.memberId, count = 1, createdAt = "$midnight - interval '1 second'")

        upload(photo, login.token).expectStatus().isOk
        upload(photo, login.token).expectStatus().isEqualTo(429).expectCode("IMAGE_DAILY_LIMIT")
    }

    @Test
    fun `저장량 한도를 넘으면 막는다`() {
        addImages(memberId = 0, count = 1, size = 1024L * 1024 * 1024)

        upload(photo).expectStatus().isEqualTo(503).expectCode("IMAGE_STORAGE_FULL")
        assertThat(savedNames()).isEmpty()
    }

    @Test
    fun `저장하다 실패하면 파일과 기록을 남기지 않는다`() {
        doThrow(IllegalStateException("저장소 오류")).`when`(store).save(endsWith("thumbnail.jpg"), any() ?: ByteArray(0))

        upload(photo).expectStatus().isEqualTo(503).expectCode("SERVICE_UNAVAILABLE")
        assertThat(savedNames()).hasSize(3).allSatisfy { assertThat(open(store.url(it)).statusCode()).isEqualTo(404) }
        assertThat(db.sql("select count(*) from common.image").query(Long::class.java).single()).isZero()
    }

    @Test
    fun `기록에 쓰지 않은 사진만 하루 뒤에 지운다`() {
        val unused = uploadAt("now() - interval '24 hours'")
        val recent = uploadAt("now() - interval '23 hours 59 minutes'")
        val used = uploadAt("now() - interval '25 hours'", usedAt = "now()")

        scheduled.scheduledTasks.forEach { it.task.runnable.run() }

        assertThat(open(unused["viewUrl"] as String).statusCode()).isEqualTo(404)
        assertThat(open(recent["viewUrl"] as String).statusCode()).isEqualTo(200)
        assertThat(open(used["viewUrl"] as String).statusCode()).isEqualTo(200)
        assertThat(db.sql("select id from common.image order by id").query(Long::class.java).list())
            .containsExactly((recent["id"] as Number).toLong(), (used["id"] as Number).toLong())
    }

    @Test
    fun `내가 올린 사진만 한 번 쓸 수 있다`() {
        val login = login()
        val id = upload(photo, login.token).data().id()

        assertThat(errorOf { transaction.executeWithoutResult { images.use(login.memberId + 1, id) } }).isEqualTo(ErrorCode.IMAGE_NOT_FOUND)
        transaction.executeWithoutResult { images.use(login.memberId, id) }
        assertThat(errorOf { transaction.executeWithoutResult { images.use(login.memberId, id) } }).isEqualTo(ErrorCode.IMAGE_NOT_FOUND)
    }

    @Test
    fun `지운 사진은 파일이 바로 없어지지만 하루 장수에는 남는다`() {
        val login = login()
        val image = upload(photo, login.token).data()
        transaction.executeWithoutResult { images.use(login.memberId, image.id()) }

        transaction.executeWithoutResult {
            images.delete(image.id())
            it.setRollbackOnly()
        }
        assertThat(open(image["viewUrl"] as String).statusCode()).describedAs("취소된 삭제").isEqualTo(200)

        transaction.executeWithoutResult { images.delete(image.id()) }
        assertThat(open(image["viewUrl"] as String).statusCode()).isEqualTo(404)
        addImages(login.memberId, count = 39)
        upload(photo, login.token).expectStatus().isEqualTo(429)
    }

    @Test
    fun `파일을 못 지워도 삭제는 끝나고 자동 삭제가 이어서 지운다`() {
        val image = uploadAt("now() - interval '25 hours'", usedAt = "now()")
        doThrow(IllegalStateException("저장소 오류")).doCallRealMethod().`when`(store).delete(any() ?: "")

        transaction.executeWithoutResult { images.delete(image.id()) }
        assertThat(open(image["viewUrl"] as String).statusCode()).isEqualTo(200)

        scheduled.scheduledTasks.forEach { it.task.runnable.run() }
        assertThat(open(image["viewUrl"] as String).statusCode()).isEqualTo(404)
    }

    @Test
    fun `저장하는 중인 사진은 자동 삭제가 지우지 않는다`() {
        val login = login()
        val image = upload(photo, login.token).data()
        db.sql("update common.image set created_at = now() - interval '25 hours'").update()

        val cleanup =
            transaction.execute {
                images.use(login.memberId, image.id())
                val running = CompletableFuture.runAsync { scheduled.scheduledTasks.forEach { it.task.runnable.run() } }
                await().until { waitingForLock() }
                running
            }!!
        cleanup.get(10, TimeUnit.SECONDS)

        assertThat(open(image["viewUrl"] as String).statusCode()).isEqualTo(200)
    }

    @Test
    fun `자동 삭제가 파일을 지우다 멈춘 사진은 쓸 수 없고 다음에 이어서 지운다`() {
        val login = login()
        val image = upload(photo, login.token).data()
        db.sql("update common.image set created_at = now() - interval '25 hours'").update()
        doCallRealMethod()
            .doThrow(IllegalStateException("저장소 오류"))
            .doCallRealMethod()
            .`when`(store)
            .delete(any() ?: "")

        runCatching { scheduled.scheduledTasks.forEach { it.task.runnable.run() } }
        assertThat(
            errorOf { transaction.executeWithoutResult { images.use(login.memberId, image.id()) } },
        ).isEqualTo(ErrorCode.IMAGE_NOT_FOUND)

        scheduled.scheduledTasks.forEach { it.task.runnable.run() }
        assertThat(open(image["viewUrl"] as String).statusCode()).isEqualTo(404)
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

    private fun uploadAt(
        createdAt: String,
        usedAt: String = "null",
    ): Map<String, Any?> {
        val image = upload(photo).expectStatus().isOk.data()
        db.sql("update common.image set created_at = $createdAt, used_at = $usedAt where id = :id").param("id", image["id"]).update()
        return image
    }

    private fun Map<String, Any?>.id() = (this["id"] as Number).toLong()

    private fun errorOf(action: () -> Unit) = catchThrowableOfType(AppException::class.java, action).code

    private fun waitingForLock() =
        db.sql("select exists(select 1 from pg_stat_activity where wait_event_type = 'Lock')").query(Boolean::class.java).single()

    private fun open(url: String): HttpResponse<ByteArray> =
        HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI(url)).build(), BodyHandlers.ofByteArray())

    private fun savedNames() = mockingDetails(store).invocations.filter { it.method.name == "save" }.map { it.getArgument<String>(0) }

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

    companion object {
        @Container
        @JvmStatic
        val rustfs: GenericContainer<*> =
            GenericContainer("rustfs/rustfs:1.1.0")
                .withCreateContainerCmdModifier {
                    it.withEntrypoint("sh", "-c", "mkdir -p /data/test && exec /etc/rustfs/entrypoint.sh rustfs")
                }.withEnv("RUSTFS_ACCESS_KEY", "test")
                .withEnv("RUSTFS_SECRET_KEY", "test-secret")
                .withExposedPorts(9000)
                .waitingFor(Wait.forHttp("/health"))

        @JvmStatic
        @DynamicPropertySource
        fun storage(registry: DynamicPropertyRegistry) {
            registry.add("viewfinder.r2.endpoint") { "http://${rustfs.host}:${rustfs.firstMappedPort}" }
        }
    }
}
