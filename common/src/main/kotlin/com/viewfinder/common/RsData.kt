package com.viewfinder.common

class RsData<T>(
    val resultCode: String = "200",
    val msg: String = "성공",
    val data: T,
)
