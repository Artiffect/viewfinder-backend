package com.viewfinder.common

import org.springframework.modulith.ApplicationModule
import org.springframework.modulith.PackageInfo

// 모든 모듈이 같이 쓰므로 하위 패키지까지 공개한다
@PackageInfo
@ApplicationModule(type = ApplicationModule.Type.OPEN)
internal class CommonModule
