# 운영 배포 (무료)

| 구성 | 서비스 | 하는 일 |
|---|---|---|
| 프론트 | Vercel (지금 그대로) | 화면. `/api/*` 를 백엔드로 넘김 |
| 백엔드 | Render (무료 웹 서비스, Docker) | `backend/` Spring Boot |
| DB | Neon (무료 PostgreSQL) | 사용자·할일 저장 |

무료라서 한동안 아무도 안 쓰면 Render 서버(15분)와 Neon DB(5분)가 잠들고,
그 뒤 첫 요청은 깨어나느라 30초~1분 정도 걸릴 수 있습니다.

순서가 중요합니다: **Neon → Render → Vercel**. 백엔드가 뜨기 전에 Vercel 의 `BACKEND_URL` 을 바꾸면 로그인이 안 됩니다.

---

## 1. Neon — DB 만들기

1. https://neon.com 가입 (카드 필요 없음)
2. 새 프로젝트 만들기
   - Region: **AWS Asia Pacific (Singapore)** — Render 와 같은 지역이라 빠름
   - Postgres 버전: 기본값
3. 대시보드의 **Connect** 에서 연결 정보 확인
   - **Connection pooling 은 끄고**(직접 연결) 주소를 봅니다. 주소에 `-pooler` 가 없는 쪽.
     (Flyway 가 테이블을 만들 때 풀러를 거치면 문제가 생길 수 있음)
   - 화면에 나오는 `postgresql://<user>:<password>@<host>/<db>?sslmode=require` 에서
     `<host>`, `<db>`, `<user>`, `<password>` 를 따로 적어 둡니다.
4. Render 에 넣을 값
   - `DB_URL` = `jdbc:postgresql://<host>/<db>?sslmode=require`
   - `DB_USERNAME` = `<user>`
   - `DB_PASSWORD` = `<password>`

테이블은 만들 필요 없습니다. 백엔드가 처음 시작할 때 Flyway 가
`backend/src/main/resources/db/migration/V1__init.sql` 로 만듭니다.

### DBeaver 로 확인하기 (선택)
새 연결 → PostgreSQL → Host `<host>`, Port `5432`, Database `<db>`, 사용자·비밀번호 입력 →
**SSL** 탭에서 *Use SSL* 체크, SSL mode `require` → 연결 테스트.
백엔드가 한 번 뜬 뒤에는 `users`, `todos`, `flyway_schema_history` 테이블이 보입니다.

---

## 2. Render — 백엔드 올리기

1. https://render.com 가입 후 GitHub 연결
2. **New → Blueprint** → `my-awesome-todo-app` 레포 선택
   - 레포 루트의 `render.yaml` 을 읽어 `todo-backend` 서비스(무료, 싱가포르, Docker)를 만듭니다.
3. 입력하라고 나오는 환경변수 채우기

   | 이름 | 값 |
   |---|---|
   | `DB_URL` | 1단계의 `jdbc:postgresql://...?sslmode=require` |
   | `DB_USERNAME` | 1단계의 사용자 |
   | `DB_PASSWORD` | 1단계의 비밀번호 |
   | `AUTH_SECRET` | **Vercel 에 설정된 `AUTH_SECRET` 과 똑같은 값** (32자 이상) |

   `COOKIE_SECURE=true` 는 `render.yaml` 에 이미 들어 있습니다.
4. 배포가 끝나면(처음엔 빌드에 몇 분) 서비스 주소가 나옵니다. 예: `https://todo-backend-xxxx.onrender.com`
5. 브라우저로 `https://todo-backend-xxxx.onrender.com/api/auth/me` 를 열어
   `{"user":null}` 이 나오면 성공.
   - 실패하면 Render 의 **Logs** 에서 `DB_URL`·비밀번호·`AUTH_SECRET` 오류를 확인하세요.

이후 `main` 에 `backend/` 변경이 머지되면 Render 가 자동으로 다시 배포합니다.

---

## 3. Vercel — 프론트를 백엔드에 연결

1. Vercel 프로젝트 → **Settings → Environment Variables**
   - `BACKEND_URL` = 2단계 주소 (`https://todo-backend-xxxx.onrender.com`, 끝에 `/` 없이)
   - `AUTH_SECRET` 이 Render 와 같은 값인지 확인 (페이지 로그인 확인에 씀)
   - 예전 `DATABASE_URL` 이 있으면 지워도 됩니다.
2. **Deployments → 최신 배포 → Redeploy** (환경변수는 다시 배포해야 반영됨)
3. 사이트에서 회원가입 → 할일 추가 → 새로고침 → 로그아웃 → 로그인 확인

---

## 문제가 생기면

| 증상 | 확인할 것 |
|---|---|
| 로그인 후 바로 로그인 화면으로 돌아감 | Vercel 과 Render 의 `AUTH_SECRET` 이 다름 |
| 모든 요청이 오래 걸리다 실패 | Vercel 의 `BACKEND_URL` 오타, 또는 Render 서비스가 아직 배포 중 |
| Render 로그에 `Connection refused`/`SSL` 오류 | `DB_URL` 끝의 `?sslmode=require`, 풀러 주소를 쓰지 않았는지 |
| Render 로그에 `Schema-validation` 오류 | 엔티티를 바꾸고 마이그레이션 SQL 을 추가하지 않음 |
| 처음 접속이 1분 가까이 걸림 | 무료 서버가 잠들었다 깨어나는 중 (정상) |

## 스키마를 바꿀 때
엔티티를 고쳤으면 `backend/src/main/resources/db/migration/` 에 `V2__무엇을_바꿨는지.sql` 처럼
**새 파일**을 추가합니다. 이미 배포된 `V1__init.sql` 은 고치지 않습니다.
(`ddl-auto: validate` 라서 SQL 과 엔티티가 다르면 서버가 시작하지 않고 알려 줍니다.)
