# 수리 견적(입찰) · 업체 컨택 API

## 흐름

```
[세입자] 하자 수리 요청 등록 (사진·카테고리·위치)        → 상태 OPEN
      ↓  (반경 안의 수리업체 목록에 노출)
[업체]   주변 요청 조회 → 견적 제출 (금액·기간·방문일)
      ↕  견적별 1:1 메시지로 문의/조율 (전화번호는 아직 비공개)
[세입자] 견적 비교 → 1개 채택                            → 상태 MATCHED
         · 채택 업체: 상세 주소 + 세입자 연락처 공개
         · 세입자: 업체 전화번호 공개
         · 나머지 견적: 자동 REJECTED
[업체]   수리 시작                                        → 상태 IN_PROGRESS
[세입자] 수리 완료 확인                                    → 상태 COMPLETED
```

업체는 먼저 **활동 지역(사업장 좌표 + 반경 1~30km)** 을 등록해야 주변 요청이 보입니다.
좌표(위도/경도)는 프론트에서 주소 검색 API(카카오 지도 등)로 변환해서 보냅니다.

## 엔드포인트

모든 요청은 `Authorization: Bearer {accessToken}` 필요.
권한: `INDIVIDUAL` = 개인(세입자), `REPAIR` = 수리·설비 업종 기업 회원.

| 권한 | 메서드 | URL | 설명 |
|---|---|---|---|
| REPAIR | PUT | `/api/v1/repair-companies/me/service-area` | 활동 지역 등록/수정 |
| REPAIR | GET | `/api/v1/repair-companies/me/service-area` | 활동 지역 조회 |
| INDIVIDUAL | POST | `/api/v1/repair-requests` | 수리 요청 등록 |
| INDIVIDUAL | GET | `/api/v1/repair-requests/me` | 내 수리 요청 목록 |
| 공통 | GET | `/api/v1/repair-requests/{id}` | 상세 (보는 사람에 따라 상세 주소 공개 여부 다름) |
| INDIVIDUAL | GET | `/api/v1/repair-requests/{id}/bids` | 내 요청에 들어온 견적 (낮은 가격순) |
| INDIVIDUAL | PATCH | `/api/v1/repair-requests/{id}/cancel` | 요청 취소 (OPEN/MATCHED) |
| INDIVIDUAL | PATCH | `/api/v1/repair-requests/{id}/complete` | 수리 완료 확인 |
| REPAIR | GET | `/api/v1/repair-requests/nearby?category=LEAK&sort=distance` | 주변 견적 요청 (sort: `latest` 기본, `distance`) |
| REPAIR | POST | `/api/v1/repair-requests/{id}/bids` | 견적 제출 (철회했던 견적이면 재제출) |
| REPAIR | PATCH | `/api/v1/repair-requests/{id}/start` | 수리 시작 (채택된 업체만) |
| REPAIR | GET | `/api/v1/bids/me` | 내가 낸 견적 목록 |
| REPAIR | PATCH | `/api/v1/bids/{bidId}` | 견적 수정 (PENDING일 때만) |
| REPAIR | PATCH | `/api/v1/bids/{bidId}/withdraw` | 견적 철회 |
| INDIVIDUAL | POST | `/api/v1/bids/{bidId}/accept` | 견적 채택 |
| 참여자 | GET | `/api/v1/bids/{bidId}/messages?afterId=0` | 메시지 조회 (afterId 이후만 → 폴링용) |
| 참여자 | POST | `/api/v1/bids/{bidId}/messages` | 메시지 전송 |

## 요청 예시

```json
// POST /api/v1/repair-requests
{
  "title": "화장실 천장 누수",
  "description": "윗집에서 물이 새는 것 같습니다. 3일째 물방울이 떨어져요.",
  "category": "LEAK",
  "regionName": "서울 동대문구 회기동",
  "addressDetail": "회기로 00, 101동 302호",
  "latitude": 37.5894,
  "longitude": 127.0577,
  "preferredDate": "2026-12-10",
  "budgetMax": 200000,
  "imageUrls": ["https://.../leak1.jpg"]
}

// POST /api/v1/repair-requests/1/bids
{ "price": 150000, "message": "누수 탐지 후 부분 방수 작업", "estimatedDays": 1, "availableDate": "2026-12-05" }

// PUT /api/v1/repair-companies/me/service-area
{ "address": "서울 동대문구 이문로 00", "latitude": 37.597, "longitude": 127.061, "radiusKm": 5 }
```

카테고리: `LEAK, MOLD, PLUMBING, ELECTRIC, BOILER, DOOR_WINDOW, WALLPAPER_FLOOR, APPLIANCE, ETC`

## 개인정보 공개 범위

| 정보 | 주변 업체 | 견적 낸 업체 | 채택된 업체 |
|---|---|---|---|
| 동 단위 지역명, 사진, 설명 | O | O | O |
| 상세 주소, 좌표 | X | X | O |
| 세입자 이름·전화번호 | X | X | O |

업체 전화번호도 세입자에게는 채택 후에만 공개됩니다. 그 전 연락은 앱 내 메시지로만 합니다.

## 알림 연동 포인트 (Role 2)

`com.dobby.domain.repair.event.RepairEvents` 의 이벤트가 발행됩니다.
알림 쪽에서 `@TransactionalEventListener` 로 받아 처리하면 됩니다.

- `RepairRequestCreated` → 반경 내 수리업체에게 "새 견적 요청"
- `BidSubmitted` → 세입자에게 "새 견적 도착"
- `BidAccepted` → 업체에게 "견적이 채택됨"
- `MessageSent` → 상대방에게 "새 메시지"

## 새로 생기는 테이블 (ddl-auto: update 시 자동 생성)

- `repair_requests`, `repair_request_images`, `repair_bids`(유니크: 요청+업체), `repair_messages`
- `users` 에 컬럼 추가: `service_address`, `service_latitude`, `service_longitude`, `service_radius_km`
