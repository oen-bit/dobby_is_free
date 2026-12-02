# 계약 · 하자 아카이빙/상호 동의 · 파일 · 커뮤니티 API

모든 요청은 `Authorization: Bearer {accessToken}` 필요 (이미지 보기 `GET /api/v1/files/{name}` 제외).

## 0. 회원 유형

| 유형 | 가입 API | 할 수 있는 것 |
|---|---|---|
| INDIVIDUAL (세입자) | `POST /api/v1/auth/signup/individual` | 계약·하자 기록·동의, 수리 요청, 커뮤니티 |
| LANDLORD (집주인) | `POST /api/v1/auth/signup/landlord` | 계약(여러 호실)·하자 기록·동의, 커뮤니티 |
| BUSINESS (기업) | `POST /api/v1/auth/signup/business` | REPAIR 업종이면 견적 입찰, 커뮤니티 |

## 1. 파일 업로드 (임시: 서버 `uploads/` 폴더, S3 연동 전까지)

| 메서드 | URL | 설명 |
|---|---|---|
| POST | `/api/v1/files` | multipart, 필드명 `files`, 최대 10장 · 장당 10MB · JPG/PNG/WEBP/GIF/HEIC |
| GET | `/api/v1/files/{storedName}` | 이미지 보기 (`<img src>` 에 바로 사용) |

응답: `[{ fileId, url, originalName, contentType, size, sha256, uploadedAt }]`
- 하자 기록에는 **fileId**, 수리 요청·게시글에는 **url** 을 넣습니다.
- 확장자가 아니라 파일 내용(매직 넘버)으로 이미지인지 검사합니다.
- sha256 = 업로드 순간 원본의 지문. 위변조 검증에 사용됩니다.

## 2. 계약 (집·호실) — 세입자·집주인 연결

```
집주인(또는 세입자)이 계약 등록 → 8자리 초대 코드 발급
→ 상대방이 코드 입력 → 연결(ACTIVE) → 하자 기록·상호 동의 가능
```

| 메서드 | URL | 설명 |
|---|---|---|
| POST | `/api/v1/leases` | 계약 등록 (초대 코드 발급) |
| POST | `/api/v1/leases/join` | `{ "inviteCode": "AB23CD45" }` 로 연결 |
| GET | `/api/v1/leases/me` | 내 계약 목록 (집주인은 여러 호실) |
| GET | `/api/v1/leases/{id}` | 상세 (계약 만료까지 남은 일수 `daysUntilEnd` 포함) |
| PUT | `/api/v1/leases/{id}` | 수정 — **상대방 연결 전에만** 가능 |
| POST | `/api/v1/leases/{id}/invite-code` | 초대 코드 재발급 |
| PATCH | `/api/v1/leases/{id}/end` | 계약 종료 (기록은 계속 조회 가능) |

```json
// POST /api/v1/leases
{ "houseName": "회기동 원룸 302호", "address": "서울 동대문구 회기로 00", "addressDetail": "302호",
  "deposit": 10000000, "monthlyRent": 500000, "maintenanceFee": 70000, "rentDueDay": 25,
  "startDate": "2026-03-01", "endDate": "2027-02-28" }
```

## 3. 하자 아카이빙 + 상호 동의

```
작성자(세입자 또는 집주인)가 사진과 함께 기록 → PENDING(상대방 확인 대기)
  ├ 상대방 동의 → AGREED (잠김: 수정·삭제 불가, 증빙 확정)
  └ 상대방 이의 → DISPUTED → 작성자가 수정 → 다시 PENDING (버전 +1)
```

| 메서드 | URL | 설명 |
|---|---|---|
| POST | `/api/v1/leases/{leaseId}/defects` | 하자 기록 등록 |
| GET | `/api/v1/leases/{leaseId}/defects?phase=MOVE_IN&status=PENDING` | 목록 (필터 선택) |
| GET | `/api/v1/leases/{leaseId}/defects/summary?phase=MOVE_IN` | 현황 (전체/대기/동의/이의/내 확인 대기 수) |
| POST | `/api/v1/leases/{leaseId}/defects/agree-all?phase=MOVE_IN` | 상대방 기록 일괄 동의 |
| GET | `/api/v1/defects/{id}` | 상세 (사진, 동의 이력) |
| PUT | `/api/v1/defects/{id}` | 수정 (작성자, AGREED 전까지) |
| DELETE | `/api/v1/defects/{id}` | 삭제 (작성자, AGREED 전까지 · 기록은 DB에 보존) |
| POST | `/api/v1/defects/{id}/agree` | 동의 (상대방) `{ "comment": "확인했습니다" }` (선택) |
| POST | `/api/v1/defects/{id}/dispute` | 이의 제기 (상대방) `{ "comment": "입주 전부터 있던 흠집 아님" }` (필수) |
| GET | `/api/v1/defects/{id}/verify` | 동의 이후 내용·사진이 그대로인지 검증 |

```json
// POST /api/v1/leases/1/defects
{ "phase": "MOVE_IN", "area": "욕실", "title": "타일 깨짐",
  "description": "세면대 아래 타일 2장 금감", "takenAt": "2026-03-01T14:20:00",
  "photoFileIds": [3, 4] }
```

단계: `MOVE_IN`(입주 시) · `RESIDENCE`(거주 중) · `MOVE_OUT`(퇴거 시)

**증빙 장치**
- `recordedAt`: 서버가 찍은 기록 시각 (조작 불가) / `takenAt`: 사진 EXIF 촬영 시각 (참고용)
- `contentHash`: 내용 + 사진 원본 SHA-256 을 묶은 지문. 동의할 때의 지문이 동의 이력에 함께 저장
- 동의 이력(`consents`)은 수정·삭제 없이 쌓임: 누가, 언제, 몇 번째 버전에, 동의/이의했는지
- 응답의 `canAgree`, `canDispute`, `editable` 로 프론트 버튼 표시 여부를 바로 판단

수리 요청과 연결: `POST /api/v1/repair-requests` 에 `"defectId": 5` 를 넣으면 해당 하자 기록과 연결됩니다.

## 4. 커뮤니티

| 메서드 | URL | 설명 |
|---|---|---|
| GET | `/api/v1/posts?category=TIP&keyword=곰팡이&sort=popular&page=0&size=20` | 목록·검색 (sort: latest / popular / views) |
| GET | `/api/v1/posts/me` | 내가 쓴 글 |
| GET | `/api/v1/posts/{id}` | 상세 (조회수 +1, `liked` 포함) |
| POST | `/api/v1/posts` | 작성 |
| PUT | `/api/v1/posts/{id}` | 수정 (작성자) |
| DELETE | `/api/v1/posts/{id}` | 삭제 (작성자) |
| POST | `/api/v1/posts/{id}/like` | 좋아요 토글 |
| GET / POST | `/api/v1/posts/{id}/comments` | 댓글 목록 / 작성 |
| PUT / DELETE | `/api/v1/comments/{id}` | 댓글 수정 / 삭제 (작성자) |

카테고리: `FREE`(자유) · `QUESTION`(질문) · `TIP`(꿀팁·정보) · `REVIEW`(집·업체 후기)

목록 응답 형식: `{ content: [...], page, size, totalElements, totalPages, hasNext }`

## 5. 알림 연동 이벤트 (Role 2)

- `DefectEvents.DefectRecorded` → 상대방에게 "하자 기록 확인 요청"
- `DefectEvents.DefectDecided` → 작성자에게 "동의/이의 결과"
- (수리 견적 관련은 `RepairEvents`, REPAIR_API.md 참고)

## 6. 새 테이블

`stored_files`, `leases`, `defects`, `defect_photos`, `defect_consents`, `posts`, `post_images`, `comments`, `post_likes`
(`ddl-auto: update` 로 실행 시 자동 생성)
