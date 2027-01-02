package com.viewfinder.shot.domain

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ShotTest {
    @Test
    fun `사진만 있어도 비공개로 만들어진다`() {
        assertThat(Shot(memberId = 1, imageId = 1).isPublic).isFalse()
    }

    @Test
    fun `위치는 지구 안에 있어야 한다`() {
        shot(location = Location(90.0, -180.0))
        assertThat(errorOf { shot(location = Location(90.1, 0.0)) }).isEqualTo(ErrorCode.SHOT_LOCATION_INVALID)
        assertThat(errorOf { shot(location = Location(0.0, 180.1)) }).isEqualTo(ErrorCode.SHOT_LOCATION_INVALID)
    }

    @Test
    fun `글은 1000자까지 쓴다`() {
        shot(content = "가".repeat(1000))
        assertThat(errorOf { shot(content = "가".repeat(1001)) }).isEqualTo(ErrorCode.SHOT_TEXT_TOO_LONG)
    }

    @Test
    fun `DB에 저장할 수 없는 글자는 거절한다`() {
        assertThat(errorOf { shot(content = "노을\u0000") }).isEqualTo(ErrorCode.SHOT_TEXT_INVALID)
    }

    @Test
    fun `찍은 날짜는 1900년부터 2100년까지 받는다`() {
        shot(shooting = ShootingInfo(takenDate = LocalDate.of(1900, 1, 1)))
        shot(shooting = ShootingInfo(takenDate = LocalDate.of(2100, 12, 31)))
        listOf(LocalDate.of(1899, 12, 31), LocalDate.of(2101, 1, 1)).forEach {
            assertThat(errorOf { shot(shooting = ShootingInfo(takenDate = it)) }).isEqualTo(ErrorCode.SHOT_VALUE_OUT_OF_RANGE)
        }
    }

    @Test
    fun `촬영값은 0보다 커야 한다`() {
        shot(shooting = ShootingInfo(iso = 1))
        assertThat(errorOf { shot(shooting = ShootingInfo(iso = 0)) }).isEqualTo(ErrorCode.SHOT_VALUE_OUT_OF_RANGE)
        assertThat(
            errorOf { shot(shooting = ShootingInfo(aperture = Double.NaN)) },
        ).isEqualTo(ErrorCode.SHOT_VALUE_OUT_OF_RANGE)
    }

    @Test
    fun `보정값은 앱에서 나올 수 있는 숫자만 받는다`() {
        shot(edit = EditInfo(app = "라이트룸", exposure = -100.0, sharpness = 150.0, temperature = 50_000.0))
        assertThat(
            errorOf { shot(edit = EditInfo(app = "라이트룸", exposure = -100.1)) },
        ).isEqualTo(ErrorCode.SHOT_VALUE_OUT_OF_RANGE)
        assertThat(
            errorOf { shot(edit = EditInfo(app = "라이트룸", sharpness = 150.1)) },
        ).isEqualTo(ErrorCode.SHOT_VALUE_OUT_OF_RANGE)
    }

    @Test
    fun `보정값을 적으면 앱이 있어야 하고 무보정과 같이 쓸 수 없다`() {
        assertThat(errorOf { shot(edit = EditInfo(app = " ", exposure = 0.5)) }).isEqualTo(ErrorCode.SHOT_EDIT_APP_REQUIRED)
        assertThat(
            errorOf { shot(unedited = true, edit = EditInfo(app = "라이트룸")) },
        ).isEqualTo(ErrorCode.SHOT_UNEDITED_WITH_EDIT)
    }

    @Test
    fun `수정할 때도 규칙을 검사한다`() {
        val shot = shot()
        assertThat(
            errorOf { shot.change(null, null, true, emptySet(), null, Location(91.0, 0.0), false, null) },
        ).isEqualTo(ErrorCode.SHOT_LOCATION_INVALID)
    }

    private fun shot(
        content: String? = null,
        shooting: ShootingInfo? = null,
        location: Location? = null,
        unedited: Boolean = false,
        edit: EditInfo? = null,
    ) = Shot(1, 1, content = content, shooting = shooting, location = location, unedited = unedited, edit = edit)

    private fun errorOf(action: () -> Unit) = catchThrowableOfType(AppException::class.java, action).code
}
