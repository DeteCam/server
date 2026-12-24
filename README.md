# DeteCam 서버

> **이 문서로 알 수 있는 것**: 점검 기록을 받아 보여 주는 서버를 켜는 법, 시험하는 법, 폴더 구조, 만들면서 정한 것.
> **상태**: 2026-12-24 기준 1차 범위 가운데 뼈대, 표 7개, 로그인, 점검 올리기와 조회, 웹 화면 3개, 개인정보 검사를 만들었습니다. 가짜 수신기의 점검으로 확인했고, 앱과는 아직 잇지 않았습니다.

앱이 마친 점검을 받아 저장하고, 웹 화면으로 보여 줍니다. 측정은 서버 없이 끝나므로 서버가 꺼져 있어도 점검에는 지장이 없습니다. 무엇을 왜 만드는지는 docs의 [서버 스펙](https://github.com/DeteCam/docs/blob/main/specs/001-server-cloud/spec.md)에, 순서는 [계획](https://github.com/DeteCam/docs/blob/main/specs/001-server-cloud/plan.md)에, 남은 일은 [서버 할 일](https://github.com/DeteCam/docs/blob/main/specs/001-server-cloud/tasks.md)에 있습니다.

처음 왔다면 [docs의 README](https://github.com/DeteCam/docs/blob/main/README.md)부터 봅니다. 일하는 규칙은 [AGENTS.md](AGENTS.md)에, 앱이 올리는 값의 뜻은 app의 [API 필드](https://github.com/DeteCam/app/blob/main/docs/앱_수신기_API_필드.md)에 있습니다.

## 1. 켜기

[Docker Desktop](https://www.docker.com/products/docker-desktop/)만 있으면 됩니다. 자바와 Node.js는 필요 없습니다. 아래 명령은 이 폴더에서 돌립니다.

**처음 한 번** 설정 파일을 만듭니다. 윈도우에서는 `cp` 대신 `copy`를 씁니다.

```
cp .env.example .env
```

**켜기.** 처음에는 필요한 것을 내려받느라 몇 분 걸립니다. `Started ServerApplication`이 나오면 켜진 것입니다.

```
docker compose up --build
```

**가짜 점검 올리기.** 다른 터미널에서 돌립니다. [fake_inspections](fake_inspections)의 점검 세 건을 앱과 같은 차례로 올립니다. 여러 번 돌려도 세 건입니다.

```
docker compose run --rm fake_inspections
```

| 주소 | 볼 수 있는 것 |
|---|---|
| http://localhost:8080 | 웹 화면. 계정은 `.env`에 적힌 관리자와 점검자입니다 |
| http://localhost:8080/swagger-ui.html | API 문서. 요청을 바로 보내 볼 수 있습니다 |

끌 때는 Ctrl-C를 누르거나 `docker compose down`을 돌립니다. 점검은 남아 있습니다. `docker compose down -v`는 **점검과 계정까지 모두 지웁니다.**

### 폰에서 접속하기

`.env`를 그대로 쓰면 이 컴퓨터에서만 접속됩니다. 예시 비밀번호가 공개되어 있어, 열어 두면 같은 Wi-Fi의 누구나 관리자로 들어올 수 있기 때문입니다. 안드로이드 에뮬레이터는 같은 컴퓨터라 그대로 `10.0.2.2`로 붙습니다.

폰에서 붙으려면 `.env`에서 네 줄을 바꾸고 `docker compose up --build`를 다시 돌립니다. 비밀값을 하나라도 예시 그대로 두면 이유를 알리고 켜지지 않습니다.

| 줄 | 바꿀 값 |
|---|---|
| `DETECAM_LISTEN` | `0.0.0.0` |
| `DETECAM_JWT_SECRET` | 아무도 모르는 32자 이상의 글 |
| `DETECAM_ADMIN_PASSWORD`, `DETECAM_INSPECTOR_PASSWORD` | 새 비밀번호. 8자 이상 |

앱에는 `localhost` 대신 컴퓨터의 IP 주소를 적습니다. 폰과 컴퓨터가 같은 Wi-Fi에 있어야 하고, 방화벽이 8080번을 막으면 열어야 합니다.

`DETECAM_DB_PASSWORD`는 이 컴퓨터 안에서만 쓰여 그대로 두어도 됩니다. 이미 켠 적이 있는데 바꾸려면, 켜 둔 채로 아래를 돌린 다음 `.env`를 같은 값으로 고치고 다시 켭니다.

```
docker compose exec database psql -U detecam -c "alter user detecam password '새 비밀번호'"
```

## 2. 폴더

```
backend/              Spring Boot
  src/main/java/io/github/detecam/
    auth/             로그인, 토큰, 역할
    room/             방
    inspection/       점검, 자리, 관측 기기, 추정
    receiver/         수신기
    storage/          방 윤곽 파일. 2차에 S3로 바꿀 때 여기만 고친다
  src/main/resources/db/migration/    DB 표를 만드는 SQL
  src/test/           API 시험, 개인정보 검사
web/                  React + TypeScript 관리 화면
fake_inspections/     가짜 수신기로 마친 점검 세 건과, 그것을 올리는 스크립트
privacy_check/        DB와 저장한 파일에 개인정보가 없는지 훑는 스크립트
openapi.json          API 문서. 앱과 웹이 여기서 코드를 만든다
Dockerfile            웹과 백엔드를 서버 하나로 묶는다
docker-compose.yml    서버와 PostgreSQL을 함께 켠다
```

## 3. 앱에서 점검 올리기

모든 주소와 필드는 [openapi.json](openapi.json)에 있습니다. 차례대로 보내는 예는 [upload_fake_inspections.mjs](fake_inspections/upload_fake_inspections.mjs)입니다.

1. `POST /api/v1/auth/login`으로 토큰을 받아 `Authorization: Bearer <토큰>`으로 붙입니다. 24시간 동안 씁니다.
2. `POST /rooms`: 방을 만들고 `id`를 받습니다. 있는 방이면 `GET /rooms`에서 고릅니다.
3. `POST /inspections`: 방의 `id`를 `room_id`로 넣고, 수신기의 `GET /status`에서 받은 `serial`, `firmware`, `model`, `calibration`을 함께 보냅니다.
4. `PUT /inspections/{id}/outline`, 그다음 `POST`로 `spots`, `observations`, `estimates`.
5. `PUT /inspections/{id}`: `status`와 `ended_at`을 보내 마칩니다.

- **어느 요청이든 다시 보내도 됩니다.** 점검은 `inspection_id`, 자리는 `seq`, 기기와 추정은 `device_id`가 같으면 하나만 남습니다.
- **모르는 필드가 있으면 400으로 거절합니다.** 수신기의 답에서 `eta_s`(측정), `advice`(추정), `desks`(방)는 빼고 보냅니다. MAC 원본이나 좌석 정보가 실수로 들어오지 않게 하려는 것입니다.
- **값의 종류를 짐작해서 바꾸지 않습니다.** 정수 자리의 `2.7`, 숫자를 글로 적은 `"1"`, 무한대는 400입니다. 시각은 초가 아니라 밀리초입니다.
- 요청 하나는 2 MB까지입니다. 넘으면 413 `too_large`입니다.
- 로그인은 같은 계정으로 5분에 10번 틀리면 429 `too_many_requests`입니다. 5분 뒤에 다시 합니다.
- 오류는 수신기와 같은 모양 `{"error": "bad_request", "message": "..."}`로 답합니다. `message`에 어느 필드가 왜 틀렸는지 있습니다.

## 4. 고치고 시험하기

백엔드 시험은 진짜 PostgreSQL 16을 잠깐 띄워 돌리므로 Docker가 켜져 있어야 합니다. 자바 21이 필요합니다. 윈도우에서는 `./mvnw` 대신 `mvnw.cmd`를 씁니다.

```
cd backend
./mvnw verify
```

웹은 Node.js 22가 필요합니다. `npm run dev`는 1절처럼 켠 서버에 요청을 넘기므로, 화면을 고치면 바로 보입니다.

```
cd web
npm ci
npm test
npm run dev
```

**API를 바꿨으면** 문서와 웹의 타입을 다시 만듭니다. 잊으면 자동 시험이 깨집니다.

```
cd backend
./mvnw test -Dtest=OpenApiTest -Dopenapi.write=true
cd ../web
npm run generate
```

**DB 표를 바꿀 때**는 있는 SQL 파일을 고치지 않고 `V2__무엇을_바꿨는지.sql`을 새로 만듭니다. 이미 만들어진 DB에도 차례로 적용됩니다.

## 5. 개인정보 검사

DB의 모든 표와 저장한 파일을 훑어, 있으면 안 되는 것을 찾습니다. 아무것도 고치지 않고, 찾은 값은 화면에 보이지 않고 있는 곳만 알립니다.

```
docker compose run --rm check_privacy
```

| 찾는 것 | 어떻게 찾나 |
|---|---|
| MAC 주소 원본 | 쌍점, 붙임표, 점으로 나눈 꼴과 붙여 쓴 꼴. 앞 3바이트 `oui`와 해시 `mac_hash`는 두어도 됩니다 |
| CSI | 이름에 `csi`가 든 필드, 25개가 넘는 숫자 목록, 글로 바꾼 긴 자료 |
| 패킷 캡처 | JSON이 아닌 파일, 파일을 통째로 넣는 열 |
| 좌석 정보, 소금값 | `seat`, `desks`, `salt` 같은 이름. 의심 책상 `suspect_desks`는 두어도 됩니다 |

사람 이름처럼 꼴이 정해지지 않은 것은 찾지 못합니다. 방 이름과 메모에 그런 것을 적지 않는 것은 사용자의 몫입니다.

규칙은 [rules.sql](privacy_check/rules.sql)에 있습니다. 규칙을 바꿨으면 일부러 넣은 보기를 모두 잡아내는지 봅니다. 시험용 DB를 따로 만들어 돌리므로 점검은 그대로입니다.

```
docker compose run --rm check_privacy sh /privacy_check/test_check_privacy.sh
```

## 6. 정한 것

| 무엇 | 고른 것 | 이유 |
|---|---|---|
| 백엔드 | Spring Boot 4.2.1, Java 21, Maven 3.9.11 | 4.2는 최종 시연(2027-06)까지 무료 지원이 이어집니다 |
| DB | PostgreSQL 16, Flyway | Flyway는 Spring Boot에 맞는 버전이 함께 옵니다 |
| 로그인 | Spring Security의 JWT(HS256) | 다른 JWT 라이브러리가 필요 없습니다 |
| API 문서 | springdoc-openapi 3.3.1 | 코드에서 문서를 만듭니다 |
| 웹 | React 19.3.1, TypeScript 5.9.3, Vite 8.4.5 | 타입을 만드는 openapi-typescript가 TypeScript 5까지만 지원합니다 |
| 처음 보는 수신기 | 점검에 적힌 `serial`로 저절로 등록합니다 | 관리자가 먼저 등록하지 않아도 점검을 올릴 수 있습니다. `hw_rev`는 비워 둡니다 |
| 첫 계정 | 서버를 켤 때 `.env`의 관리자와 점검자를 만들고, 비밀번호가 바뀌었으면 따라 바꿉니다 | 1차에는 가입 화면도 비밀번호를 바꾸는 화면도 없습니다 |
| 여는 주소 | 처음에는 이 컴퓨터에서만 붙습니다 | 예시 비밀번호가 공개되어 있습니다 |
| 로그인 시도 제한 | 계정과 접속한 주소마다 5분에 10번 | 비밀번호를 끝없이 넣어 보지 못하게 합니다. Docker Desktop에서는 접속한 주소가 모두 같게 보일 수 있습니다 |
| 방 윤곽 파일 | 점검마다 `outlines/<점검 번호>.json` 하나 | 필드 이름은 수신기의 `PUT /room`과 같습니다 |
| 방을 두 번 만들 때 | 이름, 공간, 크기가 모두 같으면 같은 방으로 봅니다 | 방에는 폰이 만든 번호가 없습니다 |
| 시각 | `ended_at`도 `phone_time_ms`처럼 밀리초입니다 | 단위를 하나로 씁니다 |
| 역할과 확인 결과의 값 | `admin`, `inspector`, `found`, `not_found`, `unknown` | 다른 값들이 모두 영어입니다 |

## 7. 아직 없는 것

- 앱과 잇기.
- 검토에서 찾은 고칠 것 셋: 끝난 시각, Pico 버전, 방 목록. [서버 할 일](https://github.com/DeteCam/docs/blob/main/specs/001-server-cloud/tasks.md) 1절과 2절에 있습니다.
- 계정을 더 만들거나 비밀번호를 바꾸는 화면, `hw_rev`를 적는 화면.
- 2차 범위: AWS 배포, HTTPS, 모델 등록부.

**인터넷에 열기 전에** `.env`의 비밀값 넷을 모두 새로 만들고 HTTPS를 붙여야 합니다. HTTPS가 없으면 비밀번호와 토큰이 그대로 오갑니다. 앞에 CloudFront 같은 것을 두면 접속한 주소가 모두 그것으로 보이므로, 로그인 시도 제한이 진짜 주소를 보게 설정해야 합니다.
