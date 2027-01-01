# ViewFinder 백엔드

사진의 촬영값·보정값·촬영지를 공유하는 서비스의 핵심 API. 웹은 `../web`(Artiffect/viewfinder-web).

## 읽을 것
- 이슈를 시작할 때: `docs/spec.md` (기능, 꼭 지킬 규칙, 이슈 순서)
- 구조나 규칙을 정하거나 바꿀 때: 옵시디언 `ViewFinder/00 ViewFinder 트리.md`에서 해당 가지. qmd 컬렉션은 `viewfinder`
  - 모듈·이벤트 2-6, DB 2-2, 코드 구조·테스트 2-8, 인증 2-3, 배포 2-5

## 결정 기록
- 기능 그릴링은 백엔드 이슈에서 한 번 하고, 결과를 해당 가지 노트에 적는다. 웹 세션이 그 노트를 읽는다.
- ✅ 사용자가 고름, 🔸 제안대로 둠, ❓ 정할 것. 사용자가 직접 고른 것만 ✅로 적는다.

## 코드
- 네이티브 쿼리는 왜 필요한지 설명하고 승인받은 뒤에 쓴다.
- 모듈끼리 물어볼 때는 `community → shot → member`로 `api`만 호출하고, 알릴 때는 이벤트를 쓴다.
- `app`은 Facade(입구, 권한, 트랜잭션) → UseCase(기능 하나) → Support(공통 조회).
- 주석은 코드로 알 수 없는 이유만 한 줄로 쓴다. 코드를 고치면 관련 주석도 고치거나 지운다.

## 테스트
- 보통 값 하나, 경계값(바로 안과 밖), 예상되는 오류만 테스트한다.
- 단순 전달, 프레임워크 기능, 같은 것을 또 확인하는 테스트는 쓰지 않는다.
- 공개 여부나 위치를 다루는 API는 통합 테스트를 같이 쓴다.

## 웹과 맞추기
- API를 바꾸면 `openapi.json`도 갱신하고, 웹보다 먼저 합친다.
- 이 저장소에는 백엔드 이슈만 만들고, 같은 기능의 웹 이슈와 서로 링크한다.

## 브랜치, 커밋, PR
- `dev`에 모으고 `main`은 배포한다. 작업 브랜치는 최신 `dev`에서 만들고 PR도 `dev`로 올린다
- `dev`와 `main`은 PR로만 바꾼다. CI(`build`)가 통과해야 합칠 수 있다
- 이슈 하나에 브랜치 하나, PR 하나. 브랜치 이름은 `유형/이슈번호-영어-이름` (예: `feat/12-photo-upload`)
- 이슈 없는 설정·문서 작업은 `유형/영어-이름`으로 하고, PR 본문에서 `Closes`를 뺀다
- 유형: feat 기능, fix 오류, refactor 구조, perf 성능, test 테스트, docs 문서, chore 설정
- PR 제목도 커밋과 같은 형식(`유형: 한글 제목`). 할 수 있게 된 일이나 바꾼 이유가 보이게 40자 안팎으로 쓴다. `dev`에는 스쿼시로 합치고, 합친 커밋에는 본문을 넣지 않는다. 합친 브랜치는 지운다
- 배포는 `dev → main` PR을 머지 커밋으로 합친다. 배포 순서는 백엔드 → 웹
- 배포된 서비스의 급한 오류는 `main`에서 `fix/` 브랜치를 만들어 `main`에 합치고, 바로 `main → dev` PR을 머지 커밋으로 합친다
- PR 본문은 `.github/pull_request_template.md`를 따르고, 해당 없는 항목은 지운다
- PR을 올리기 전에 안티그래비티(`agy`)로 적대적 리뷰를 한다. 비밀 파일이 없도록 커밋된 파일만 복제한 폴더에서 돌린다
- PR을 올리면 `@coderabbitai review` 댓글을 단다. AI 리뷰의 지적은 코드와 맞춰 보고 맞는 것만 고친다

## Agent skills

### Issue tracker
이슈와 스펙은 GitHub Issues(`Artiffect/viewfinder-backend`)에 둔다. `docs/agents/issue-tracker.md` 참고.

### Triage labels
기본 라벨 5개를 이름 그대로 쓴다. `docs/agents/triage-labels.md` 참고.

### Domain docs
single-context. 용어는 루트 `GLOSSARY.md`, 결정의 원본은 옵시디언 노트, 큰 기술 결정만 `docs/adr/`에 요약한다. `docs/agents/domain.md` 참고.
