package com.viewfinder.common.image

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.io.path.createTempFile
import kotlin.io.path.deleteIfExists

@Service
internal class ImageFacade(
    private val uploadImage: UploadImageUseCase,
) {
    // 큰 사진 여러 장을 같이 펼치면 메모리가 모자라고, 하루 장수와 저장량도 넘을 수 있다
    // shortcut: 서버 한 대에서만 한 장씩 처리한다. 서버를 늘리면 DB나 Redis로 순서를 정한다
    private val turn = Semaphore(1, true)

    fun upload(
        memberId: Long,
        photo: MultipartFile,
    ): UploadedImage {
        if (!turn.tryAcquire(20, TimeUnit.SECONDS)) throw AppException(ErrorCode.SERVICE_UNAVAILABLE)
        try {
            val file = createTempFile("photo-")
            try {
                photo.transferTo(file)
                return uploadImage(memberId, file)
            } finally {
                file.deleteIfExists()
            }
        } finally {
            turn.release()
        }
    }
}
