package com.viewfinder

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import java.io.File
import java.net.URI

@Import(TestDatabase::class)
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = RANDOM_PORT)
class OpenApiTest(
    @LocalServerPort private val port: Int,
) {
    @Test
    fun `openapi 파일이 실제 API와 같다`() {
        val file = File("../openapi.json")
        val saved = if (file.exists()) file.readText() else ""
        val actual = URI("http://localhost:$port/v3/api-docs").toURL().readText() + "\n"
        file.writeText(actual)

        assertThat(actual).describedAs("openapi.json을 새로 썼다. 같이 커밋한다").isEqualTo(saved)
    }
}
