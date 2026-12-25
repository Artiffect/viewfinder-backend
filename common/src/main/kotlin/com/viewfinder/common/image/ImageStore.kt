package com.viewfinder.common.image

interface ImageStore {
    fun save(
        name: String,
        jpeg: ByteArray,
    )

    fun delete(name: String)

    /** 길어도 1시간 뒤에는 열리지 않는 주소 */
    fun url(name: String): String
}
