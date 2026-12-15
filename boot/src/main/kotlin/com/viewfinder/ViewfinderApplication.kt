package com.viewfinder

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

// Spring Modulith가 이 패키지 바로 아래를 모듈로 본다
@SpringBootApplication
class ViewfinderApplication

fun main(args: Array<String>) {
    runApplication<ViewfinderApplication>(*args)
}
