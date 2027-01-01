package com.viewfinder.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val KOREA = ZoneId.of("Asia/Seoul")

/** 하루 제한을 세기 시작하는 한국의 오늘 0시 */
fun startOfToday(): Instant = LocalDate.now(KOREA).atStartOfDay(KOREA).toInstant()
