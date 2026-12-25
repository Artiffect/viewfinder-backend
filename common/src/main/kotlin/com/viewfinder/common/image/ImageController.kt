package com.viewfinder.common.image

import com.viewfinder.common.RsData
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.security.Principal

@RestController
internal class ImageController(
    private val facade: ImageFacade,
) {
    @PostMapping("/api/images", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun upload(
        @RequestPart photo: MultipartFile,
        principal: Principal,
    ): RsData<UploadedImage> = RsData(data = facade.upload(principal.name.toLong(), photo))
}
