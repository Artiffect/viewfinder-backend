package com.viewfinder.notification.api

import org.springframework.modulith.NamedInterface
import org.springframework.modulith.PackageInfo

// 다른 모듈에는 이 패키지만 공개한다
@PackageInfo
@NamedInterface("api")
internal class NotificationApiPackage
