# 마이그레이션 가이드

## 실행 순서

기존 데이터베이스에 다음 순서로 마이그레이션을 실행하세요.

### 1단계: Task 테이블에 use_yn 추가
```sql
-- 파일: add_use_yn_to_tasks.sql 실행
```

### 2단계: Potential 테이블에 use_yn 추가
```sql
-- 파일: add_use_yn_to_potentials.sql 실행
```

### 3단계: Potential 공통코드 테이블 생성 및 FK 추가
```sql
-- 파일: add_potential_common_codes.sql 실행
-- 이 파일은 다음을 포함합니다:
--   - common_profit_recognition_timing 테이블 생성
--   - common_yoy_profit_improvement 테이블 생성
--   - common_business_plan_reflection 테이블 생성
--   - potentials 테이블에 FK 컬럼 추가
--   - 초기 데이터 삽입
```

## 통합 마이그레이션 (권장)

또는 `migration.sql` 파일의 최신 마이그레이션 섹션을 실행할 수 있습니다.
`migration.sql` 파일에는 위의 모든 마이그레이션이 순서대로 포함되어 있습니다.

## 실행 방법

### 방법 1: 개별 파일 실행
```bash
# MariaDB/MySQL 클라이언트 사용
mysql -u [username] -p [database_name] < add_use_yn_to_tasks.sql
mysql -u [username] -p [database_name] < add_use_yn_to_potentials.sql
mysql -u [username] -p [database_name] < add_potential_common_codes.sql
```

### 방법 2: 통합 파일 실행
```bash
# migration.sql 파일 실행 (최신 마이그레이션 포함)
mysql -u [username] -p [database_name] < migration.sql
```

### 방법 3: SQL 클라이언트에서 직접 실행
1. 데이터베이스 클라이언트(예: DBeaver, MySQL Workbench, HeidiSQL) 연결
2. 각 SQL 파일을 순서대로 열어서 실행
3. 또는 migration.sql 파일 전체 실행

## 주의사항

- **백업 필수**: 마이그레이션 실행 전 데이터베이스 백업을 수행하세요.
- **순서 준수**: 위 순서대로 실행해야 외래키 제약조건 오류를 방지할 수 있습니다.
- **트랜잭션**: 각 마이그레이션은 독립적으로 실행되며, 실패 시 해당 부분만 롤백됩니다.

