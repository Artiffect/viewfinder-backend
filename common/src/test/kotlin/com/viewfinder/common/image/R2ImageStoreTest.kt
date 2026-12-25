package com.viewfinder.common.image

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant

class R2ImageStoreTest {
    private val store = R2ImageStore("https://r2.invalid", "bucket", "access", "very-secret")

    @Test
    fun `주소는 1시간짜리이고 비밀키가 들어가지 않는다`() {
        val url = store.url("a/view.jpg", Instant.parse("2026-12-23T10:29:59Z"))

        assertThat(url)
            .startsWith("https://r2.invalid/bucket/a/view.jpg?")
            .contains("X-Amz-Date=20261223T100000Z", "X-Amz-Expires=3600", "X-Amz-Signature=")
            .doesNotContain("very-secret")
    }

    @Test
    fun `30분 동안은 같은 주소를 준다`() {
        val first = store.url("a/view.jpg", Instant.parse("2026-12-23T10:00:00Z"))

        assertThat(store.url("a/view.jpg", Instant.parse("2026-12-23T10:29:59Z"))).isEqualTo(first)
        assertThat(store.url("a/view.jpg", Instant.parse("2026-12-23T10:30:00Z"))).isNotEqualTo(first)
    }
}
