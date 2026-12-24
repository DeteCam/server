# server 작업 규칙

> **이 문서로 알 수 있는 것**: server 저장소에만 해당하는 규칙. 목표, 요구사항, 검증 · 문서 규칙은 [docs의 AGENTS.md](https://github.com/DeteCam/docs/blob/main/AGENTS.md)가 기준이다.

## 먼저 읽을 것

1. [docs README](https://github.com/DeteCam/docs/blob/main/README.md): 무엇을 만들고 어디까지 왔나
2. [docs AGENTS.md](https://github.com/DeteCam/docs/blob/main/AGENTS.md): 목표와 지킬 것
3. [할 일](https://github.com/DeteCam/docs/blob/main/할_일.md): 지금 할 일과 기다리는 것
4. [서버 스펙](https://github.com/DeteCam/docs/blob/main/specs/001-server-cloud/spec.md), [계획](https://github.com/DeteCam/docs/blob/main/specs/001-server-cloud/plan.md), [서버 할 일](https://github.com/DeteCam/docs/blob/main/specs/001-server-cloud/tasks.md): 무엇을 왜 만들고 무엇이 남았나
5. 이 저장소의 [README](README.md), 그리고 app의 [API 계약](https://github.com/DeteCam/app/blob/main/docs/앱_수신기_API_계약.md)과 [필드](https://github.com/DeteCam/app/blob/main/docs/앱_수신기_API_필드.md): 켜는 법과, 앱이 올리는 값의 뜻

## 이 저장소의 규칙

1. **스펙은 docs 저장소에 있다.** 하는 일, 주소, 한도를 바꾸려면 [서버 스펙](https://github.com/DeteCam/docs/blob/main/specs/001-server-cloud/spec.md)부터 고친다. 두 저장소의 PR은 본문에서 서로 링크한다.
2. **측정은 서버 없이 끝난다.** 재는 동안 폰이나 수신기가 서버를 부르게 만들지 않는다. 이유는 [D20](https://github.com/DeteCam/docs/blob/main/design/결정과_근거.md#d20-서버는-기록과-모델-배포만-맡는다)에 있다.
3. **서버는 계산하지 않는다.** 판정, 위치, 신뢰도는 수신기가 낸 값을 그대로 저장하고 보여 준다. 실패한 측정도 숨기지 않는다.
4. **받지 않는 것이 있다.** 아래는 필드도 열도 만들지 않는다.
   - 다른 사람 기기의 MAC 주소 원본, CSI, 패킷 캡처
   - 좌석 배치도와 책상 후보 `desks`(R10)
   - 재는 동안에만 쓰는 남은 시간 `eta_s`와 안내 `advice`
5. **모르는 필드는 400으로 거절한다.** 조용히 버리면 4번의 값이 들어와도 아무도 모른다. `application.yml`의 이 설정을 풀지 않는다.
6. **필드 이름과 단위는 새로 짓지 않는다.** app의 계약 문서 둘이 기준이고, DB의 열도 같은 이름을 쓴다.
7. **결과는 "확정"이 아니라 "의심"으로 보여 준다.** 값을 화면의 말로 바꾸는 곳은 `web/src/wording.ts` 하나다.
8. **비밀값은 `.env`에만 둔다.** `.env`는 올리지 않고, `.env.example`에는 공개해도 되는 예시 값만 적는다. 예시 값 그대로면 서버를 켠 컴퓨터에서만 접속된다. 이 동작을 바꾸지 않는다.
9. 폴더와 코드의 이름은 영어로, 주석과 화면에 보이는 글은 한국어로 쓴다.
10. 커밋 범위는 맨 위 폴더 이름이고 밑줄은 붙임표로 바꾼다. `backend`, `web`, `fake-inspections`, `privacy-check`다. 여러 폴더나 맨 위 파일만 고쳤으면 뺀다.
11. 병합은 커밋을 하나로 합치는 스쿼시로만 한다. 나머지는 [함께 일하는 규칙](https://github.com/DeteCam/.github/blob/main/CONTRIBUTING.md)을 따른다.
12. 커밋과 PR에 AI 도구 흔적을 남기지 않는다.

## 바꿀 때 함께 고칠 것

| 바꾼 것 | 함께 할 일 |
|---|---|
| 동작 | 그 동작을 보는 시험을 같은 PR에 넣는다. 거절할 요청이면 거절되는지도 본다 |
| API의 주소, 요청, 답 | `openapi.json`과 `web/src/api_schema.ts`를 명령으로 다시 만든다. 손으로 고치지 않는다 |
| 앱이 할 일 | [앱 SPEC-003](https://github.com/DeteCam/app/blob/main/specs/003-server-sync/spec.md)을 고친다. 올리는 차례나 오류를 바꿨을 때다 |
| DB 표 | 있는 SQL은 두고 `V2__무엇을_바꿨는지.sql`을 더한다. 서버 스펙 6절도 고친다 |
| 개인정보 검사의 규칙 | `test_check_privacy.sh`에 잡아낼 보기를 더한다 |
| 도구의 버전 | README 6절과 [서버 계획](https://github.com/DeteCam/docs/blob/main/specs/001-server-cloud/plan.md) 3절을 고친다 |

API 문서와 타입을 다시 만드는 명령은 README 4절에 있다.

## 시험

PR을 열면 아래 셋이 저절로 돈다. 올리기 전에 바꾼 쪽을 먼저 돌려 본다.

| 자동 검사 | 보는 것 | 내 컴퓨터에서 돌리는 법 |
|---|---|---|
| `backend` | 진짜 PostgreSQL 16에 붙인 API와 개인정보 시험 | `backend`에서 `./mvnw verify`. Docker와 자바 21이 있어야 한다 |
| `web` | 타입이 `openapi.json`과 같은지, 시험과 빌드 | `web`에서 `npm ci`, `npm test`, `npm run build`. Node.js 22가 있어야 한다 |
| `together` | 명령 하나로 켜지는지, 껐다 켜고 다시 올려도 세 건인지, 개인정보가 없는지 | README 1절과 5절의 명령. Docker만 있으면 된다 |

지어낸 점검으로 통과한 것은 서버의 동작이다. 탐지 성능의 근거로 적지 않는다.
