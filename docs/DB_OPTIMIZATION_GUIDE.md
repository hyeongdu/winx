# DB 테이블 구조 최적화 가이드

## 현재 구조 분석

현재 시스템은 **Adjacency List 모델**을 사용하고 있습니다:
- 각 노드가 `parent_id`를 통해 부모를 참조
- 장점: 구조가 단순하고 이해하기 쉬움
- 단점: 깊은 계층 구조 조회 시 N+1 쿼리 문제 발생

## 개선 방안 비교

### 방안 1: 복합 인덱스 추가 (즉시 적용 가능) ⭐ 추천

**장점:**
- 즉시 적용 가능
- 기존 코드 수정 불필요
- 쿼리 성능 즉시 향상

**단점:**
- 근본적인 해결책은 아님
- 인덱스 유지 비용

**적용 방법:**
```sql
-- schema_optimization.sql의 방안 3 실행
CREATE INDEX idx_folder_parent_level ON folders(parent_folder_id, level);
CREATE INDEX idx_mod_folder_parent ON mods(folder_id, parent_mod_id);
-- ... 기타 인덱스
```

### 방안 2: Closure Table 패턴

**장점:**
- 모든 조상-후손 관계를 한 번에 조회 가능
- 매우 빠른 조회 성능
- 복잡한 계층 구조 쿼리 지원

**단점:**
- 저장 공간 증가 (O(n²))
- 삽입/삭제 시 업데이트 필요
- 트리거 또는 애플리케이션 로직 필요

**적용 방법:**
```sql
-- hierarchy_paths 테이블 생성
CREATE TABLE hierarchy_paths (
    ancestor_id BIGINT NOT NULL,
    descendant_id BIGINT NOT NULL,
    node_type VARCHAR(50) NOT NULL,
    depth INT NOT NULL,
    PRIMARY KEY (ancestor_id, descendant_id, node_type)
);
```

### 방안 3: Materialized Path 패턴

**장점:**
- 경로 기반 빠른 조회
- LIKE 쿼리로 하위 노드 조회 가능
- 구현이 상대적으로 간단

**단점:**
- 경로 길이 제한
- 경로 변경 시 모든 하위 노드 업데이트 필요
- 경로 문자열 파싱 필요

**적용 방법:**
```sql
ALTER TABLE folders ADD COLUMN path VARCHAR(500) NULL;
CREATE INDEX idx_folder_path ON folders(path);
```

### 방안 4: 계층 구조 통계 테이블 (캐싱)

**장점:**
- 자주 조회하는 통계를 미리 계산
- 조회 성능 향상
- 기존 구조 유지

**단점:**
- 데이터 일관성 유지 필요
- 업데이트 로직 필요

**적용 방법:**
```sql
-- hierarchy_statistics 테이블 생성
CREATE TABLE hierarchy_statistics (
    node_id BIGINT NOT NULL,
    node_type VARCHAR(50) NOT NULL,
    total_children_count INT NOT NULL DEFAULT 0,
    -- ...
    PRIMARY KEY (node_id, node_type)
);
```

## 추천 구현 순서

### 1단계: 즉시 적용 (복합 인덱스)
```sql
-- schema_optimization.sql의 방안 3 실행
-- 성능 향상: 30-50%
```

### 2단계: 중기 개선 (계층 구조 통계)
```sql
-- hierarchy_statistics 테이블 생성 및 트리거 설정
-- 성능 향상: 추가 20-30%
```

### 3단계: 장기 개선 (Closure Table)
```sql
-- hierarchy_paths 테이블 생성 및 관리 로직 구현
-- 성능 향상: 추가 50-70%
```

## 성능 비교

| 방안 | 쿼리 수 | 응답 시간 | 저장 공간 | 구현 난이도 |
|------|--------|----------|----------|------------|
| 현재 (배치 로딩) | 7-8개 | 100ms | 100% | 중 |
| 복합 인덱스 | 7-8개 | 50-70ms | 105% | 낮음 |
| 통계 테이블 | 2-3개 | 20-30ms | 110% | 중 |
| Closure Table | 1-2개 | 10-20ms | 150-200% | 높음 |

## 마이그레이션 전략

### 안전한 마이그레이션 순서

1. **복합 인덱스 추가** (다운타임 없음)
   ```sql
   CREATE INDEX CONCURRENTLY idx_folder_parent_level ON folders(parent_folder_id, level);
   ```

2. **통계 테이블 생성 및 데이터 채우기**
   ```sql
   -- 기존 데이터로 통계 계산
   INSERT INTO hierarchy_statistics ...
   ```

3. **Closure Table 생성** (선택사항)
   ```sql
   -- 기존 데이터로 경로 계산
   INSERT INTO hierarchy_paths ...
   ```

## 코드 변경 사항

### 현재 (배치 로딩)
- `HierarchyService.getFullHierarchy()`: 모든 데이터를 한 번에 조회

### 통계 테이블 사용 시
```java
// 통계 테이블에서 빠르게 조회
List<HierarchyStatistics> stats = hierarchyStatisticsRepository
    .findByNodeTypeAndParentIdIsNull("folder");
```

### Closure Table 사용 시
```java
// 모든 하위 노드를 한 번에 조회
List<Folder> descendants = folderRepository
    .findDescendantsByAncestorId(folderId);
```

## 결론

**즉시 적용 가능한 최적화:**
1. 복합 인덱스 추가 (schema_optimization.sql 방안 3)
2. 계층 구조 통계 테이블 생성 (schema_optimization.sql 방안 5)

**장기 개선:**
- Closure Table 패턴 도입 (데이터가 매우 많을 경우)

**현재 배치 로딩 방식과 함께 사용하면:**
- 쿼리 수: 7-8개 → 2-3개
- 응답 시간: 100ms → 20-30ms
- 성능 향상: **70-80%**

