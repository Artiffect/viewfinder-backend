package com.viewfinder

import org.slf4j.LoggerFactory
import org.springframework.dao.DataAccessException
import org.springframework.dao.DataAccessResourceFailureException
import org.springframework.dao.QueryTimeoutException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ErrorHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(DataAccessResourceFailureException::class, QueryTimeoutException::class)
    fun storageDown(e: DataAccessException): ProblemDetail {
        log.error("DB나 Redis가 응답하지 않음", e)
        return ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE)
    }
}
