package com.viewfinder.common.image

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.http.SdkHttpMethod
import software.amazon.awssdk.http.SdkHttpRequest
import software.amazon.awssdk.http.auth.aws.signer.AwsV4FamilyHttpSigner
import software.amazon.awssdk.http.auth.aws.signer.AwsV4HttpSigner
import software.amazon.awssdk.http.auth.spi.signer.HttpSigner
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import java.net.URI
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

private const val REGION = "auto"
private const val URL_CHANGE_SECONDS = 30 * 60L

@Component
class R2ImageStore(
    @Value("\${viewfinder.r2.endpoint}") private val endpoint: String,
    @Value("\${viewfinder.r2.bucket}") private val bucket: String,
    @Value("\${viewfinder.r2.access-key}") accessKey: String,
    @Value("\${viewfinder.r2.secret-key}") secretKey: String,
) : ImageStore {
    private val credentials = AwsBasicCredentials.create(accessKey, secretKey)
    private val signer = AwsV4HttpSigner.create()
    private val client =
        S3Client
            .builder()
            .endpointOverride(URI(endpoint))
            .region(Region.of(REGION))
            .credentialsProvider(StaticCredentialsProvider.create(credentials))
            .forcePathStyle(true)
            // AWS가 새로 넣은 검사값을 R2가 모두 지원하지는 않는다
            .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
            .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
            .httpClient(UrlConnectionHttpClient.create())
            .overrideConfiguration { it.apiCallTimeout(Duration.ofSeconds(20)) }
            .build()

    override fun save(
        name: String,
        jpeg: ByteArray,
    ) {
        client.putObject(
            {
                it
                    .bucket(bucket)
                    .key(name)
                    .contentType("image/jpeg")
                    .cacheControl("private, max-age=86400")
            },
            RequestBody.fromBytes(jpeg),
        )
    }

    override fun delete(name: String) {
        client.deleteObject { it.bucket(bucket).key(name) }
    }

    override fun url(name: String): String = url(name, Instant.now())

    // 30분 동안은 같은 주소를 줘서 브라우저가 받은 사진을 다시 쓰게 한다
    internal fun url(
        name: String,
        now: Instant,
    ): String {
        val signedAt = Instant.ofEpochSecond(now.epochSecond / URL_CHANGE_SECONDS * URL_CHANGE_SECONDS)
        val request =
            SdkHttpRequest
                .builder()
                .method(SdkHttpMethod.GET)
                .uri(URI("$endpoint/$bucket/$name"))
                .build()
        return signer
            .sign {
                it
                    .identity(credentials)
                    .request(request)
                    .putProperty(AwsV4FamilyHttpSigner.SERVICE_SIGNING_NAME, "s3")
                    .putProperty(AwsV4HttpSigner.REGION_NAME, REGION)
                    .putProperty(AwsV4FamilyHttpSigner.AUTH_LOCATION, AwsV4FamilyHttpSigner.AuthLocation.QUERY_STRING)
                    .putProperty(AwsV4FamilyHttpSigner.EXPIRATION_DURATION, Duration.ofHours(1))
                    .putProperty(AwsV4FamilyHttpSigner.PAYLOAD_SIGNING_ENABLED, false)
                    .putProperty(AwsV4FamilyHttpSigner.DOUBLE_URL_ENCODE, false)
                    .putProperty(HttpSigner.SIGNING_CLOCK, Clock.fixed(signedAt, ZoneOffset.UTC))
            }.request()
            .uri
            .toString()
    }
}
