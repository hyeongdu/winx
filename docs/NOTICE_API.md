# 공지사항 API (Notice API)

## 개요

공지사항 등록·수정·삭제 및 조회 API.  
Base URL: `/api/be/v2/notices`

---

## 목차

| # | Method | Path | 설명 |
|---|--------|------|------|
| 1 | POST | `/v2/notices` | 공지사항 등록 |
| 2 | PUT | `/v2/notices/{noticeId}` | 공지사항 수정 |
| 3 | DELETE | `/v2/notices/{noticeId}` | 공지사항 삭제 |
| 4 | GET | `/v2/notices` | 공지사항 목록 조회 (페이징) |
| 5 | GET | `/v2/notices/{noticeId}` | 공지사항 상세 조회 |
| 6 | GET | `/v2/notices/{noticeId}/attachments/{attachmentId}` | 첨부파일 다운로드 |
| 7 | GET | `/v2/notices/dashboard` | 대시보드 최신 공지 TOP 3 |

---

## 1. 공지사항 등록

**POST** `/v2/notices`

Content-Type: `multipart/form-data`

### Request Parts

| Part | Type | 필수 | 설명 |
|------|------|------|------|
| `request` | JSON (application/json) | Y | 공지사항 정보 |
| `files` | MultipartFile[] | N | 첨부파일 목록 |

#### `request` JSON 필드

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `title` | String | Y | 제목 |
| `content` | String | Y | 내용 |
| `startDate` | LocalDate | Y | 게시 시작일 (예: `2026-03-01`) |
| `endDate` | LocalDate | Y | 게시 종료일 (예: `2026-03-31`) |
| `status` | boolean | N | 활성 여부 (true=활성, false=비활성) |
| `businessId` | Long | N | 공지 대상 사업부 ID |
| `roleCodes` | String[] | N | 열람 가능 역할 코드 목록 (예: `["ROLE_ADMIN"]`) |

### Response

```json
{
  "success": true,
  "data": null
}
```

---

## 2. 공지사항 수정

**PUT** `/v2/notices/{noticeId}`

Content-Type: `multipart/form-data`

### Path Variable

| 변수 | 타입 | 설명 |
|------|------|------|
| `noticeId` | Long | 수정할 공지사항 ID |

### Request Parts

| Part | Type | 필수 | 설명 |
|------|------|------|------|
| `request` | JSON (application/json) | Y | 공지사항 수정 정보 |
| `files` | MultipartFile[] | N | 새로 추가할 첨부파일 |

#### `request` JSON 필드

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `title` | String | Y | 제목 |
| `content` | String | Y | 내용 |
| `startDate` | LocalDate | Y | 게시 시작일 |
| `endDate` | LocalDate | Y | 게시 종료일 |
| `status` | boolean | N | 활성 여부 |
| `businessId` | Long | N | 공지 대상 사업부 ID |
| `roleCodes` | String[] | N | 열람 가능 역할 코드 목록 |
| `attachments` | AttachmentResponse[] | N | **유지할** 기존 첨부파일 목록 — 포함되지 않은 첨부파일은 삭제됨 |

#### `attachments` 항목 구조

| 필드 | 타입 | 설명 |
|------|------|------|
| `attachmentId` | Long | 첨부 ID |
| `fileName` | String | 원본 파일명 |
| `downloadUrl` | String | 다운로드 URL |

### Response

```json
{
  "success": true,
  "data": null
}
```

---

## 3. 공지사항 삭제

**DELETE** `/v2/notices/{noticeId}`

### Path Variable

| 변수 | 타입 | 설명 |
|------|------|------|
| `noticeId` | Long | 삭제할 공지사항 ID |

### Response

```json
{
  "success": true,
  "data": null
}
```

> Soft delete — `is_active` 컬럼을 `false`로 변경하며, DB에서 실제 행을 삭제하지 않습니다.

---

## 4. 공지사항 목록 조회 (페이징)

**GET** `/v2/notices`

### Query Parameters

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---------|------|------|--------|------|
| `businessId` | Long | Y | — | 사업부 ID |
| `page` | int | N | `0` | 페이지 번호 (0부터 시작) |
| `size` | int | N | `20` | 페이지 크기 |
| `sort` | String | N | `regDtm,desc` | 정렬 기준 (예: `regDtm,desc`) |
| `lang` | String | N | `ko` | 언어 코드 |
| `keyword` | String | N | — | 검색어 (제목·내용·작성자) |

### Response

```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": 1,
        "title": "시스템 점검 안내",
        "startDate": "2026-03-01",
        "endDate": "2026-03-31",
        "isActive": true,
        "regDtm": "2026-03-01T10:00:00",
        "roles": ["ROLE_ADMIN"],
        "regName": "홍길동",
        "regPosition": "책임"
      }
    ],
    "totalElements": 100,
    "totalPages": 5,
    "size": 20,
    "number": 0
  }
}
```

#### `NoticeSummaryDto` 필드

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | 공지사항 ID |
| `title` | String | 제목 |
| `startDate` | LocalDate | 게시 시작일 |
| `endDate` | LocalDate | 게시 종료일 |
| `isActive` | Boolean | 활성 여부 |
| `regDtm` | LocalDateTime | 등록일시 |
| `roles` | String[] | 열람 가능 역할 목록 |
| `regName` | String | 작성자 이름 |
| `regPosition` | String | 작성자 직급 |

---

## 5. 공지사항 상세 조회

**GET** `/v2/notices/{noticeId}`

### Path Variable

| 변수 | 타입 | 설명 |
|------|------|------|
| `noticeId` | Long | 조회할 공지사항 ID |

### Response

```json
{
  "success": true,
  "data": {
    "id": 1,
    "businessId": 10,
    "title": "시스템 점검 안내",
    "content": "3월 1일 오전 2시~4시 점검 예정입니다.",
    "startDate": "2026-03-01",
    "endDate": "2026-03-31",
    "isActive": true,
    "roleCodes": ["ROLE_ADMIN", "ROLE_USER"],
    "regName": "홍길동",
    "regDtm": "2026-03-01T10:00:00",
    "attachments": [
      {
        "attachmentId": 101,
        "fileName": "notice.pdf",
        "downloadUrl": "/v2/notices/1/attachments/101"
      }
    ]
  }
}
```

#### `NoticeDetailResponse` 필드

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | 공지사항 ID |
| `businessId` | Long | 사업부 ID |
| `title` | String | 제목 |
| `content` | String | 내용 |
| `startDate` | LocalDate | 게시 시작일 |
| `endDate` | LocalDate | 게시 종료일 |
| `isActive` | Boolean | 활성 여부 |
| `roleCodes` | String[] | 열람 가능 역할 코드 목록 (전체 대상이면 `["999"]`) |
| `regName` | String | 작성자 이름 (없으면 ID) |
| `regDtm` | LocalDateTime | 등록일시 |
| `attachments` | AttachmentResponse[] | 첨부파일 목록 |

---

## 6. 첨부파일 다운로드

**GET** `/v2/notices/{noticeId}/attachments/{attachmentId}`

### Path Variables

| 변수 | 타입 | 설명 |
|------|------|------|
| `noticeId` | Long | 공지사항 ID |
| `attachmentId` | Long | 첨부파일 ID |

### Response

- Content-Type: 파일 형식에 따라 자동 결정 (기본: `application/octet-stream`)
- Header: `Content-Disposition: attachment; filename*=UTF-8''<인코딩된 파일명>`
- Body: 파일 바이너리

> 존재하지 않거나 해당 공지사항 소속이 아닌 첨부파일 요청 시 `ATTACHMENT_FILE_NOT_FOUND` 오류 반환.

---

## 7. 대시보드 최신 공지 TOP 3

**GET** `/v2/notices/dashboard`

### Query Parameters

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---------|------|------|--------|------|
| `businessId` | Long | N | — | 사업부 ID (미입력 시 전체) |
| `lang` | String | N | `ko` | 언어 코드 |

### Response

```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "title": "시스템 점검 안내",
      "regName": "홍길동",
      "regPosition": "책임",
      "regDtm": "2026-03-01T10:00:00"
    }
  ]
}
```

#### `NoticeTopSummaryDto` 필드

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | 공지사항 ID |
| `title` | String | 제목 |
| `regName` | String | 작성자 이름 |
| `regPosition` | String | 작성자 직급 |
| `regDtm` | LocalDateTime | 등록일시 |

---

## 공통 오류 응답

```json
{
  "success": false,
  "errorCode": "ATTACHMENT_FILE_NOT_FOUND",
  "message": "첨부파일을 찾을 수 없습니다."
}
```
