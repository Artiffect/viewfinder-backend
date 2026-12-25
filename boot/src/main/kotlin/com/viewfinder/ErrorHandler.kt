package com.viewfinder

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import org.springframework.dao.DataAccessResourceFailureException
import org.springframework.dao.QueryTimeoutException
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.security.core.AuthenticationException
import org.springframework.transaction.CannotCreateTransactionException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.WebRequest
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

@RestControllerAdvice
class ErrorHandler : ResponseEntityExceptionHandler() {
    @ExceptionHandler
    fun expected(e: AppException): ProblemDetail = problem(e.code)

    @ExceptionHandler
    fun noLogin(e: AuthenticationException): ProblemDetail = problem(ErrorCode.LOGIN_REQUIRED)

    @ExceptionHandler(
        DataAccessResourceFailureException::class,
        QueryTimeoutException::class,
        CannotCreateTransactionException::class,
    )
    fun storageDown(e: RuntimeException): ProblemDetail {
        logger.error("DB나 Redis가 응답하지 않음", e)
        return problem(ErrorCode.SERVICE_UNAVAILABLE)
    }

    @ExceptionHandler
    fun unexpected(e: Exception): ProblemDetail {
        logger.error("예상하지 못한 오류", e)
        return problem(ErrorCode.INTERNAL_SERVER_ERROR)
    }

    override fun handleMaxUploadSizeExceededException(
        ex: MaxUploadSizeExceededException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any> = ResponseEntity.status(status).body(problem(ErrorCode.IMAGE_TOO_LARGE))

    // 없는 주소, 잘못된 JSON처럼 스프링이 만드는 오류에도 code를 붙인다
    override fun createResponseEntity(
        body: Any?,
        headers: HttpHeaders,
        statusCode: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any> {
        if (body is ProblemDetail) body.setProperty("code", HttpStatus.valueOf(statusCode.value()).name)
        return super.createResponseEntity(body, headers, statusCode, request)
    }

    private fun problem(code: ErrorCode): ProblemDetail {
        val problem = ProblemDetail.forStatusAndDetail(code.status, code.message)
        problem.setProperty("code", code.name)
        return problem
    }
}
