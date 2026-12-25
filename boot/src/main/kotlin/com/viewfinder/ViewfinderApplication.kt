package com.viewfinder

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

// Spring Modulith가 이 패키지 바로 아래를 모듈로 본다
@SpringBootApplication
@EnableScheduling
class ViewfinderApplication

fun main(args: Array<String>) {
    runApplication<ViewfinderApplication>(*args)
}
