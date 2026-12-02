# 회원가입 · 로그인 API

| 권한 | 메서드 | URL | 설명 |
|---|---|---|---|
| 없음 | POST | `/api/v1/auth/signup/individual` | 개인(세입자) 회원가입 |
| 없음 | POST | `/api/v1/auth/signup/business` | 기업 회원가입 (GENERAL / REPAIR) |
| 없음 | POST | `/api/v1/auth/login` | 로그인 → accessToken, refreshToken 발급 |
| 없음 | POST | `/api/v1/auth/refresh` | accessToken 재발급 (refreshToken 도 새로 교체됨) |
| 로그인 | GET | `/api/v1/users/me` | 내 정보 |
| 로그인 | POST | `/api/v1/users/me/logout` | 로그아웃 (refreshToken 무효화) |

## 예시

```json
// POST /api/v1/auth/signup/individual
{ "email": "tenant@test.com", "password": "test1234", "name": "김세입", "phone": "010-1234-5678" }

// POST /api/v1/auth/signup/business
{ "email": "repair@test.com", "password": "test1234", "name": "박사장", "phone": "02-123-4567",
  "businessNumber": "123-45-67890", "companyName": "회기설비", "businessSector": "REPAIR" }

// POST /api/v1/auth/login
{ "email": "tenant@test.com", "password": "test1234" }

// 응답
{ "grantType": "Bearer", "accessToken": "eyJ...", "accessTokenExpiresIn": 3600000,
  "refreshToken": "eyJ...", "user": { "id": 1, "userType": "INDIVIDUAL", ... } }

// POST /api/v1/auth/refresh
{ "refreshToken": "eyJ..." }
```

## 규칙
- 비밀번호: 8~64자, 영문+숫자 포함
- 전화번호·사업자번호는 하이픈 있어도 되고, 숫자만 저장됨
- 로그인 실패 시 "이메일 또는 비밀번호가 올바르지 않습니다" (어느 쪽이 틀렸는지 알려주지 않음)
- 토큰 없이 호출 → 401 `A001`, 권한 없음 → 403 `C002` (JSON 본문 포함)
- 프론트: API가 401을 주면 `/auth/refresh` 로 재발급 → 그것도 401이면 로그인 화면으로

## Swagger 테스트 순서
1. `http://localhost:8080/swagger-ui/index.html`
2. 회원가입 → 로그인 → 응답의 accessToken 복사
3. 오른쪽 위 **Authorize** 버튼에 토큰 붙여넣기 (Bearer 는 안 붙여도 됨)
4. 이제 수리 요청·견적 API 호출 가능
