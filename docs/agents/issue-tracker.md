# Issue tracker: GitHub

이슈와 스펙은 GitHub Issues에 둔다. 모든 작업은 저장소 안에서 `gh`로 한다.

## 기본 명령
- 만들기: `gh issue create --title "..." --body "..."` (여러 줄 본문은 heredoc)
- 읽기: `gh issue view <번호> --json number,title,body,labels,comments`
- 목록: `gh issue list --state open --json number,title,body,labels,comments` (필요하면 `--label`, `--state`로 거른다)
- 하위 이슈로 만들기: `gh issue create --parent <상위 번호> ...`, 이미 있는 이슈는 `gh issue edit <상위 번호> --add-sub-issue <하위 번호>`
- 댓글: `gh issue comment <번호> --body "..."`
- 라벨: `gh issue edit <번호> --add-label "..."` / `--remove-label "..."`
- 닫기: `gh issue close <번호> --comment "..."`

## Pull requests as a triage surface
**PRs as a request surface: no.** _(외부 PR도 기능 요청으로 받으려면 `yes`로 바꾼다. `/triage`가 이 값을 읽는다.)_

이슈와 PR은 번호를 함께 쓴다. `#42`만 있으면 `gh pr view 42`로 먼저 확인하고, 없으면 `gh issue view 42`로 읽는다.

## 스킬이 쓰는 표현
- "publish to the issue tracker": GitHub 이슈를 만든다
- "fetch the relevant ticket": 위의 읽기 명령으로 본문, 라벨, 댓글을 읽는다

## Wayfinding operations
`/wayfinder`가 쓴다. 지도(map) 이슈 하나 아래에 티켓을 하위 이슈로 둔다.

- 지도: `wayfinder:map` 라벨을 붙인 이슈. 본문에 Notes / Decisions-so-far / Fog를 적는다
- 티켓: 지도의 하위 이슈. 라벨은 `wayfinder:research`, `wayfinder:prototype`, `wayfinder:grilling`, `wayfinder:task` 중 하나
- 막힘 표시: GitHub 이슈 의존성을 쓴다. `gh api --method POST repos/{owner}/{repo}/issues/<막힌 번호>/dependencies/blocked_by -F issue_id=<막는 이슈의 id>`. id는 이슈 번호가 아니라 `gh api repos/{owner}/{repo}/issues/<번호> --jq .id` 값이다
- 다음 티켓: 지도의 열린 하위 이슈 중 `issue_dependencies_summary.blocked_by`가 0이고 담당자가 없는 것. 여러 개면 지도에 적힌 순서대로
- 맡기: 작업 전에 `gh issue edit <번호> --add-assignee @me`부터 한다
- 끝내기: 답을 댓글로 남기고 이슈를 닫은 뒤, 지도의 Decisions-so-far에 요약과 링크를 적는다
