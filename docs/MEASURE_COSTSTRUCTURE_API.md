# Cost Structure API 인수인계 문서

> **Base URL**: `/api/be/v2/cost-structure`  
> **Controller 위치**: `com.lge.winx.biz.measure.coststructure.api.CostStructureController`

---

## 화면별 API 매핑 요약

| 구분 | 메서드 | 엔드포인트 |
|------|--------|-----------|
| Query | GET | `/` — Cost Structure 전체 조회 |
| Query | GET | `/account` — 계정별 Measure 목록 조회 (페이징) |

---

## 주요 파라미터

### DisplayType

두 API 모두 `displayType` 파라미터로 조회 소스를 결정한다.

| 값 | 설명 | 데이터 소스 |
|----|------|-----------|
| `PLAN` (기본값) | Plan 데이터만 | `MeasurePotentialPlan` + `MeasurePotentialPlanDetail` |
| `ACTFC` | Act/FC 데이터만 | `MeasurePotential` + `MeasurePotentialDetail` |
| `BOTH` | Plan + Act/FC 동시 | 양쪽 모두 조회 |

### Measure 포함 조건 (공통)

DB에서 raw 데이터 조회 시 아래 조건을 모두 만족하는 Measure만 포함한다.
- `isActive = true`
- `status IN (START, COMPLETED)`
- `level IN (IL2, IL3, IL4)`
- `measureAccountCode ≠ AC0052` (기타 KPIs 제외)

---

## 주요 정책

### GET `/` — Cost Structure 전체 조회

> **구현**: `CostStructureQueryService.getCostStructure()`

```
1. initiativeContextQueryPort.findInitiativeIdsByNode()
        → businessId / moduleId / workstreamId / projectId / initiativeId로 Initiative ID 목록 확정

2. resolveRows() → CostStructureQuerydslRepository.find{Plan|ActFc|Both}Rows()
        → DisplayType에 따라 raw 데이터 조회 (환율 미적용, account1 정보 미포함)

3. accountInfoEnrichHelper.enrich()
        → account2Code로 MeasureAccount 조회, account1 정보(부모 코드/명칭) enrichment

4. exchangeRateMapHelper.build() → data.applyExchangeRate()
        → 외화 환율 적용 (하단 환율 계산 섹션 참고)

5. buildFlatRows()
        → account1 소계 행 + account2 행 순서로 flat 리스트 구성
        → 정렬: account1SortOrder → account2SortOrder

6. buildNamedSummaryRow("Operating Income", ...) / buildNamedSummaryRow("Ordinary Profit", ...)
        → 합계 행 생성 (하단 계산식 섹션 참고)
```

**응답 행 순서**: `[일반 rows] → [Operating Income] → [Non-Operating rows] → [Ordinary Profit]`

---

### GET `/account` — 계정별 Measure 목록 조회

> **구현**: `CostStructureAccountQueryService.getCostStructureByAccount()`

```
1. initiativeContextQueryPort.findInitiativeIdsByNode()
        → Initiative ID 목록 확정

2. CostStructureQuerydslRepository.countAccountItems()
        → 페이지네이션용 전체 건수 조회

3. CostStructureQuerydslRepository.findAccountItems()
        → accountCode 기준 필터 + 페이징 적용, raw 데이터 조회

4. exchangeRateMapHelper.build() → 환율 적용

5. DisplayType에 따라 응답 조립
        → PLAN/ACTFC: totalAmount + amountJan~Dec + amountQ1~Q4
        → BOTH: plan/actfc 각각 위 필드 포함
```

---

## 계산식

### Operating Income

> **메서드**: `buildNamedSummaryRow("Operating Income", regularAccount2Rows, displayType)`

```
Operating Income = Σ account2 행 금액
    (AC0051 영업외이익, AC0052 기타KPIs 제외한 모든 account2 행의 월별 합산)
```

### Ordinary Profit

> **메서드**: `buildNamedSummaryRow("Ordinary Profit", allAccount2Rows, displayType)`

```
Ordinary Profit = Operating Income + Non-Operating (AC0051 영업외이익)
    regularAccount2Rows + nonOpAccount2Rows
```

### 환율 계산 (공통 유틸)

> **헬퍼**: `ExchangeRateMapHelper.build()` — 여러 서비스에서 공통으로 사용

```
1. KRW는 환율 적용 없이 그대로 사용
2. 외화(KRW 외 통화)는 businessId + year 기준으로 월별 환율 조회
        → ExchangeRateQueryUseCase.getExchangeRates()
        → Map<currencyCode, ExchangeRateByMonth> 구성
3. CostStructureMeasureData.applyExchangeRate()
        → 월별 금액 × 해당 월 환율 → KRW로 변환
        → total은 변환된 월별 금액 재합산
```

> **공유 범위**: `CostStructureQueryService`, `CostStructureAccountQueryService` 양쪽에서 동일한 `ExchangeRateMapHelper`를 주입받아 사용한다.

---
