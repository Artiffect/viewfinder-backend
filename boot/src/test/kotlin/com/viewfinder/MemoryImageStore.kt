package com.viewfinder

import com.viewfinder.common.image.ImageStore
import org.springframework.boot.test.context.TestComponent
import org.springframework.context.annotation.Primary

@Primary
@TestComponent
class MemoryImageStore : ImageStore {
    val files = mutableMapOf<String, ByteArray>()
    var failOn: String? = null

    override fun save(
        name: String,
        jpeg: ByteArray,
    ) {
        if (failOn?.let(name::endsWith) == true) error("R2 오류")
        files[name] = jpeg
    }

    override fun delete(name: String) {
        files.remove(name)
    }

    override fun url(name: String) = "https://photos.test/$name"
}
