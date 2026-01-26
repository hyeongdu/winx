-- WinX Hierarchy Database Schema (Performance Optimized)
-- MariaDB용 계층 구조 테이블 생성 스크립트 (성능 최적화 버전)
-- 
-- 계층 구조:
-- root_folder/folder 1/.../folder n/module/workstream/project/initiative/measure
--
-- 생성 규칙:
-- MOD 하위: WS 또는 Measure
-- WS 하위: INI 또는 PRJ
-- PRJ 하위: INI 또는 Measure
-- INI 하위: Measure만
-- Measure: 하위 노드 생성 불가
--
-- 성능 최적화:
-- 1. node_folders: folder_path, folder_path_hash, root_folder_id 추가
-- 2. node_measures: hierarchy_path, hierarchy_path_hash, folder_depth 추가
-- 3. 복합 인덱스 추가로 쿼리 성능 향상

-- 데이터베이스 생성 (필요시)
-- CREATE DATABASE IF NOT EXISTS winxdb_new CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- USE winxdb_new;

-- 기존 테이블 삭제 (외래키 제약조건 때문에 역순으로 삭제)
-- 동일한 테이블명이 있으면 삭제하고 새로 생성
SET FOREIGN_KEY_CHECKS = 0;

-- 자식 테이블부터 삭제 (외래키 참조하는 테이블)
DROP TABLE IF EXISTS gate_approvers;
DROP TABLE IF EXISTS gate_requests;
DROP TABLE IF EXISTS tasks;
DROP TABLE IF EXISTS potentials;
DROP TABLE IF EXISTS node_measures;
DROP TABLE IF EXISTS node_initiatives;
DROP TABLE IF EXISTS node_projects;
DROP TABLE IF EXISTS node_workstreams;
DROP TABLE IF EXISTS node_modules;
DROP TABLE IF EXISTS node_folders;
DROP TABLE IF EXISTS common_potential_account;
DROP TABLE IF EXISTS common_task_status;
DROP TABLE IF EXISTS common_measure_status;
DROP TABLE IF EXISTS common_gate_approver_status;
DROP TABLE IF EXISTS common_gate_request_status;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS common_user_permissions;
DROP TABLE IF EXISTS common_frequencies;
DROP TABLE IF EXISTS common_oh_accounts;
DROP TABLE IF EXISTS common_legal_entities;
DROP TABLE IF EXISTS common_cost_centers;
DROP TABLE IF EXISTS common_measure_type;
DROP TABLE IF EXISTS qnas;
DROP TABLE IF EXISTS faqs;
DROP TABLE IF EXISTS notices;
DROP TABLE IF EXISTS bookmarks;

SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================
-- 공통코드 테이블 (알파벳 순서)
-- =====================================================

-- 3. common_cost_centers 테이블 (Cost Center 공통코드)
CREATE TABLE IF NOT EXISTS common_cost_centers (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    cost_center_code VARCHAR(50) NOT NULL UNIQUE,
    cost_center_name VARCHAR(200) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    INDEX idx_cost_center_code (cost_center_code),
    -- 성능 최적화: use_yn 필터링 및 정렬 최적화
    INDEX idx_use_yn_sort (use_yn, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. common_frequencies 테이블 (Frequency 공통코드)
CREATE TABLE IF NOT EXISTS common_frequencies (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    frequency_code VARCHAR(50) NOT NULL UNIQUE,
    frequency_name VARCHAR(200) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    INDEX idx_frequency_code (frequency_code),
    -- 성능 최적화: use_yn 필터링 및 정렬 최적화
    INDEX idx_use_yn_sort (use_yn, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. common_gate_approver_status 테이블 (개별 승인자 승인 상태)
CREATE TABLE IF NOT EXISTS common_gate_approver_status (
    status_code INT NOT NULL PRIMARY KEY,
    status_name VARCHAR(50) NOT NULL,
    description VARCHAR(200) NULL,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. common_gate_request_status 테이블 (승인 요청 상태)
CREATE TABLE IF NOT EXISTS common_gate_request_status (
    status_code INT NOT NULL PRIMARY KEY,
    status_name VARCHAR(50) NOT NULL,
    description VARCHAR(200) NULL,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. common_legal_entities 테이블 (Legal Entity 공통코드)
CREATE TABLE IF NOT EXISTS common_legal_entities (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    legal_entity_code VARCHAR(50) NOT NULL UNIQUE,
    legal_entity_name VARCHAR(200) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    INDEX idx_legal_entity_code (legal_entity_code),
    -- 성능 최적화: use_yn 필터링 및 정렬 최적화
    INDEX idx_use_yn_sort (use_yn, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. common_measure_status 테이블 (Measure 상태 코드)
CREATE TABLE IF NOT EXISTS common_measure_status (
    status_code TINYINT UNSIGNED NOT NULL PRIMARY KEY,
    levelup_action_name VARCHAR(50) NOT NULL,
    gate_level_name VARCHAR(10) NULL,
    description VARCHAR(200) NULL,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. common_measure_type 테이블 (Measure Type 공통코드)
CREATE TABLE IF NOT EXISTS common_measure_type (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    category_code VARCHAR(50) NOT NULL UNIQUE,
    category_name VARCHAR(200) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    INDEX idx_category_code (category_code),
    -- 성능 최적화: use_yn 필터링 및 정렬 최적화
    INDEX idx_use_yn_sort (use_yn, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. common_oh_accounts 테이블 (OH Account 공통코드)
CREATE TABLE IF NOT EXISTS common_oh_accounts (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    oh_account_code VARCHAR(50) NOT NULL UNIQUE,
    account_number VARCHAR(10) NULL,
    oh_account_name VARCHAR(200) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    INDEX idx_oh_account_code (oh_account_code),
    INDEX idx_account_number (account_number),
    -- 성능 최적화: use_yn 필터링 및 정렬 최적화
    INDEX idx_use_yn_sort (use_yn, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. common_potential_account 테이블 (Potential Account 공통코드 - 계층 구조)
CREATE TABLE IF NOT EXISTS common_potential_account (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    parent_category_id INT NULL,
    category_code VARCHAR(50) NOT NULL UNIQUE,
    category_name VARCHAR(200) NOT NULL,
    category_name_en VARCHAR(200) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    FOREIGN KEY (parent_category_id) REFERENCES common_potential_account(id) ON DELETE CASCADE,
    INDEX idx_parent_category (parent_category_id),
    INDEX idx_category_code (category_code),
    -- 성능 최적화: 부모별 조회 및 정렬 최적화
    INDEX idx_parent_use_yn_sort (parent_category_id, use_yn, sort_order),
    -- 성능 최적화: 최상위 조회 및 정렬 최적화
    INDEX idx_use_yn_sort (use_yn, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. common_task_status 테이블 (Task 상태 코드)
CREATE TABLE IF NOT EXISTS common_task_status (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    status_code VARCHAR(50) NOT NULL UNIQUE,
    status_name VARCHAR(100) NOT NULL,
    description VARCHAR(200) NULL,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    INDEX idx_status_code (status_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. common_user_permissions 테이블 (사용자 권한구분 공통코드)
-- users 테이블의 외래 키 제약 조건을 위해 먼저 생성되어야 함
DROP TABLE IF EXISTS common_user_permissions;
CREATE TABLE common_user_permissions (
    permission_code INT NOT NULL PRIMARY KEY,
    permission_name VARCHAR(50) NOT NULL,
    description VARCHAR(200) NULL,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    INDEX idx_permission_code (permission_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. common_profit_recognition_timing 테이블 (수익반영시점 공통코드)
CREATE TABLE IF NOT EXISTS common_profit_recognition_timing (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    timing_code VARCHAR(50) NOT NULL UNIQUE,
    timing_name VARCHAR(200) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    INDEX idx_timing_code (timing_code),
    -- 성능 최적화: use_yn 필터링 및 정렬 최적화
    INDEX idx_use_yn_sort (use_yn, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. common_yoy_profit_improvement 테이블 (전년비 수익개선 공통코드)
CREATE TABLE IF NOT EXISTS common_yoy_profit_improvement (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    improvement_code VARCHAR(50) NOT NULL UNIQUE,
    improvement_name VARCHAR(200) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    INDEX idx_improvement_code (improvement_code),
    -- 성능 최적화: use_yn 필터링 및 정렬 최적화
    INDEX idx_use_yn_sort (use_yn, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 16. common_business_plan_reflection 테이블 (사업계획 반영유무 공통코드)
CREATE TABLE IF NOT EXISTS common_business_plan_reflection (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    reflection_code VARCHAR(50) NOT NULL UNIQUE,
    reflection_name VARCHAR(200) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    INDEX idx_reflection_code (reflection_code),
    -- 성능 최적화: use_yn 필터링 및 정렬 최적화
    INDEX idx_use_yn_sort (use_yn, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 사용자 및 계층 구조 테이블
-- =====================================================

-- 14. users 테이블 (사용자 정보)
-- common_user_permissions 테이블이 먼저 생성되어야 함
DROP TABLE IF EXISTS users;
CREATE TABLE users (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    password VARCHAR(255) NOT NULL COMMENT '비밀번호',
    name VARCHAR(100) NOT NULL COMMENT '사람 이름',
    email VARCHAR(255) NOT NULL,
    company VARCHAR(100) NOT NULL COMMENT '소속회사',
    department VARCHAR(100) NOT NULL COMMENT '부서',
    permission_code INT NOT NULL COMMENT '권한구분 (common_user_permissions 공통코드에서 선택)',
    use_yn BOOLEAN NOT NULL DEFAULT TRUE COMMENT '재직여부 (TRUE: 재직, FALSE: 퇴직)',
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성날짜',
    modified_date DATETIME NULL,
    CONSTRAINT fk_users_permission_code FOREIGN KEY (permission_code) REFERENCES common_user_permissions(permission_code),
    INDEX idx_email (email),
    INDEX idx_permission_code (permission_code),
    INDEX idx_use_yn (use_yn)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. folders 테이블 (Folder - 성능 최적화 버전)
-- root folder 아래 최대 5개 sub folder만 생성 가능 (총 6개 레벨)
CREATE TABLE IF NOT EXISTS node_folders (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    description TEXT NULL,
    parent_folder_id BIGINT NULL,
    creator_id VARCHAR(255) NULL,
    folder_pmo_id VARCHAR(255) NULL COMMENT 'PMO 담당자 ID (최상위 폴더만)',
        -- 승인권한 정보 (_id 접미사 버전)
    pmo_id VARCHAR(100) NULL COMMENT 'PMO 승인자 ID',
    controller_id VARCHAR(100) NULL COMMENT 'Controller 승인자 ID',
    module_leader_id VARCHAR(100) NULL COMMENT 'Module Leader ID',
    board_coach_id VARCHAR(100) NULL COMMENT 'Board Coach ID',
    level INT NOT NULL DEFAULT 1 COMMENT '폴더 깊이 (root folder=1, 최대 6)',
    sort_order INT NOT NULL DEFAULT 0,
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    is_visible BOOLEAN NOT NULL DEFAULT TRUE COMMENT '사업 표시 여부 (ADMIN/PMO 제외한 권한자에게 표시할지 여부)',
        -- 성능 최적화: 경로 관련 컬럼 추가
    -- folder_path: 루트 폴더부터 현재 폴더까지의 경로 (폴더 ID만 포함)
    -- 예: /1/2/3 (root_folder_id=1, folder1_id=2, folder2_id=3)
    -- 주의: root folder 아래 최대 5개 sub folder만 생성 가능 (총 6개 레벨)
    -- 각 ID 최대 19자 + 슬래시 = 20자, 6개 레벨 = 최대 120자 (여유 포함 200자)
    folder_path VARCHAR(200) NULL COMMENT '루트 폴더부터 현재 폴더까지의 경로 (폴더 ID만): /1/2/3/...',
    folder_path_hash BIGINT NULL COMMENT '경로 해시값 (성능 최적화)',
    root_folder_id BIGINT NULL COMMENT '최상위 폴더 ID (루트 폴더)',
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,


    FOREIGN KEY (parent_folder_id) REFERENCES node_folders(id) ON DELETE CASCADE,
    FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (folder_pmo_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (root_folder_id) REFERENCES node_folders(id) ON DELETE SET NULL,
    FOREIGN KEY (pmo_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (controller_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (module_leader_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (board_coach_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_parent_folder (parent_folder_id),
    INDEX idx_level (level),
    INDEX idx_creator_id (creator_id),
    INDEX idx_folder_pmo_id (folder_pmo_id),
    INDEX idx_pmo_id (pmo_id),
    INDEX idx_controller_id (controller_id),
    INDEX idx_module_leader_id (module_leader_id),
    INDEX idx_board_coach_id (board_coach_id),
    INDEX idx_use_yn_sort (use_yn, sort_order),
    -- 성능 최적화: 자식 노드 조회 및 정렬 최적화
    INDEX idx_parent_use_yn_sort (parent_folder_id, use_yn, sort_order),
    -- 성능 최적화: level 기반 조회 최적화
    INDEX idx_level_use_yn_sort (level, use_yn, sort_order),
    -- 성능 최적화: 경로 관련 인덱스
    -- 주의: MariaDB prefix 인덱스는 최대 3072 bytes (UTF8MB4 기준 약 768 characters)
    -- root folder 아래 최대 5개 sub folder만 생성 가능하므로 200자로 충분
    INDEX idx_folder_path_prefix (folder_path(200)) COMMENT '경로 prefix 검색용 (상위 폴더 검색 최적화)',
    INDEX idx_folder_path_hash (folder_path_hash) COMMENT '경로 해시 검색용',
    INDEX idx_root_folder_id (root_folder_id) COMMENT '루트 폴더 조회용',
    -- 성능 최적화: 복합 인덱스
    INDEX idx_root_folder_use_yn (root_folder_id, use_yn) COMMENT '루트 폴더 + 사용 여부',
    INDEX idx_path_hash_use_yn (folder_path_hash, use_yn) COMMENT '경로 해시 + 사용 여부'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 16. modules 테이블 (MOD - Module)
CREATE TABLE IF NOT EXISTS node_modules (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    description TEXT NULL,
    folder_id BIGINT NOT NULL,
    creator_id VARCHAR(255) NULL,
    leader_id VARCHAR(255) NULL,
    -- 승인권한 정보 (node_measure와 동일)
    module_leader_id VARCHAR(100) NULL COMMENT 'Module Leader ID',
    board_coach_id VARCHAR(100) NULL COMMENT 'Board Coach ID',
    pmo_id VARCHAR(100) NULL COMMENT 'PMO 승인자 ID',
    controller_id VARCHAR(100) NULL COMMENT 'Controller 승인자 ID',
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    FOREIGN KEY (folder_id) REFERENCES node_folders(id) ON DELETE CASCADE,
    FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (leader_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (module_leader_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (board_coach_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (pmo_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (controller_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_folder_id (folder_id),
    INDEX idx_creator_id (creator_id),
    INDEX idx_leader_id (leader_id),
    INDEX idx_module_leader_id (module_leader_id),
    INDEX idx_board_coach_id (board_coach_id),
    INDEX idx_pmo_id (pmo_id),
    INDEX idx_controller_id (controller_id),
    -- 성능 최적화: 부모 폴더별 조회 최적화
    INDEX idx_folder_use_yn (folder_id, use_yn)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 17. workstreams 테이블 (WS - Workstream)
CREATE TABLE IF NOT EXISTS node_workstreams (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    description TEXT NULL,
    module_id BIGINT NOT NULL,
    creator_id VARCHAR(255) NULL,
    -- 승인권한 정보 (node_measure와 동일)
    module_leader_id VARCHAR(100) NULL COMMENT 'Module Leader ID',
    board_coach_id VARCHAR(100) NULL COMMENT 'Board Coach ID',
    pmo_id VARCHAR(100) NULL COMMENT 'PMO 승인자 ID',
    controller_id VARCHAR(100) NULL COMMENT 'Controller 승인자 ID',
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    FOREIGN KEY (module_id) REFERENCES node_modules(id) ON DELETE CASCADE,
    FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (module_leader_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (board_coach_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (pmo_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (controller_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_module_id (module_id),
    INDEX idx_creator_id (creator_id),
    INDEX idx_module_leader_id (module_leader_id),
    INDEX idx_board_coach_id (board_coach_id),
    INDEX idx_pmo_id (pmo_id),
    INDEX idx_controller_id (controller_id),
    -- 성능 최적화: 부모 모듈별 조회 최적화
    INDEX idx_module_use_yn (module_id, use_yn)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 18. projects 테이블 (PRJ - Project)
CREATE TABLE IF NOT EXISTS node_projects (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    description TEXT NULL,
    workstream_id BIGINT NULL,
    creator_id VARCHAR(255) NULL,
    -- 승인권한 정보 (node_measure와 동일)
    module_leader_id VARCHAR(100) NULL COMMENT 'Module Leader ID',
    board_coach_id VARCHAR(100) NULL COMMENT 'Board Coach ID',
    pmo_id VARCHAR(100) NULL COMMENT 'PMO 승인자 ID',
    controller_id VARCHAR(100) NULL COMMENT 'Controller 승인자 ID',
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    FOREIGN KEY (workstream_id) REFERENCES node_workstreams(id) ON DELETE CASCADE,
    FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (module_leader_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (board_coach_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (pmo_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (controller_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_workstream_id (workstream_id),
    INDEX idx_creator_id (creator_id),
    INDEX idx_module_leader_id (module_leader_id),
    INDEX idx_board_coach_id (board_coach_id),
    INDEX idx_pmo_id (pmo_id),
    INDEX idx_controller_id (controller_id),
    -- 성능 최적화: 부모 워크스트림별 조회 최적화
    INDEX idx_workstream_use_yn (workstream_id, use_yn),
    -- workstream_id는 반드시 있어야 함
    CHECK (workstream_id IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 19. initiatives 테이블 (INI - Initiative)
CREATE TABLE IF NOT EXISTS node_initiatives (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    description TEXT NULL,
    workstream_id BIGINT NULL,
    project_id BIGINT NULL,
    creator_id VARCHAR(255) NULL,
    -- 승인권한 정보 (node_measure와 동일)
    module_leader_id VARCHAR(100) NULL COMMENT 'Module Leader ID',
    board_coach_id VARCHAR(100) NULL COMMENT 'Board Coach ID',
    pmo_id VARCHAR(100) NULL COMMENT 'PMO 승인자 ID',
    controller_id VARCHAR(100) NULL COMMENT 'Controller 승인자 ID',
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    FOREIGN KEY (workstream_id) REFERENCES node_workstreams(id) ON DELETE CASCADE,
    FOREIGN KEY (project_id) REFERENCES node_projects(id) ON DELETE CASCADE,
    FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (module_leader_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (board_coach_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (pmo_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (controller_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_workstream_id (workstream_id),
    INDEX idx_project_id (project_id),
    INDEX idx_creator_id (creator_id),
    INDEX idx_module_leader_id (module_leader_id),
    INDEX idx_board_coach_id (board_coach_id),
    INDEX idx_pmo_id (pmo_id),
    INDEX idx_controller_id (controller_id),
    -- 성능 최적화: 부모 노드별 조회 최적화
    INDEX idx_workstream_use_yn (workstream_id, use_yn),
    INDEX idx_project_use_yn (project_id, use_yn),
    -- workstream_id 또는 project_id 중 하나는 반드시 있어야 함
    CHECK (
        (workstream_id IS NOT NULL) OR 
        (project_id IS NOT NULL)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- Measure 및 관련 테이블
-- =====================================================

-- 20. measures 테이블 (Measure - 성능 최적화 버전)
CREATE TABLE IF NOT EXISTS node_measures (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    measure_id VARCHAR(50) NOT NULL UNIQUE COMMENT '자동 생성 (애플리케이션 레벨에서 처리)',
    name VARCHAR(200) NOT NULL,
    description TEXT NULL,
    creator_id VARCHAR(255) NOT NULL,
    gate_level TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Gate 단계 (0: IL0, 1: IL1, 2: IL2, 3: IL3, 4: IL4)',
    -- 부모 노드 (MOD, WS, PRJ, INI 중 하나)
    module_id BIGINT NULL COMMENT 'MODULE',
    workstream_id BIGINT NULL COMMENT 'WORKSTREAM',
    project_id BIGINT NULL,
    initiative_id BIGINT NULL,
    -- Measure 상세 정보
    measure_type_id INT NULL COMMENT 'MEASURE TYPE',
    implementation_risk VARCHAR(50) NULL,
    legal_entity_id INT NULL COMMENT 'LEGAL ENTITY',
    cost_center_id INT NULL COMMENT 'COST CENTER',
    oh_account_id INT NULL COMMENT 'OH ACCOUNT',
    measure_owner VARCHAR(100) NULL,
    module_leader_id VARCHAR(100) NULL COMMENT 'Module Leader ID',
    board_coach_id VARCHAR(100) NULL COMMENT 'Board Coach ID',
    pmo_id VARCHAR(100) NULL COMMENT 'PMO 승인자 ID',
    controller_id VARCHAR(100) NULL COMMENT 'Controller 승인자 ID',
    incremental_measure VARCHAR(50) NULL,
    frequency VARCHAR(50) NULL COMMENT '개선효과유형 (Once, Continuous)',
    included_in_financial_planning VARCHAR(50) NULL,
    documentation_of_assumptions TEXT NULL,
    root_folder_id BIGINT NULL COMMENT '최상위 폴더 ID (성능 최적화용)',
    -- 성능 최적화: 계층 경로 관련 컬럼 추가
    -- hierarchy_path: 전체 계층 경로 (root_folder/folder1/.../folder_n/module/workstream/project/initiative)
    -- 규칙: project는 workstream 아래에 옵션으로 생성되며, project가 있으면 project 아래에 initiative가 생성되고,
    --       project가 없으면 workstream 바로 아래에 initiative가 생성됨 (initiative는 항상 필수)
    -- 예시 1 (project 없는 경우): /1/2/3/10/20/40
    --   /1: root_folder ID
    --   /2: sub folder 1 ID
    --   /3: sub folder 2 ID
    --   /10: module ID
    --   /20: workstream ID
    --   /40: initiative ID (workstream 바로 아래)
    -- 예시 2 (project 있는 경우): /1/2/10/20/30/40
    --   /1: root_folder ID
    --   /2: sub folder 1 ID
    --   /10: module ID
    --   /20: workstream ID
    --   /30: project ID (옵션)
    --   /40: initiative ID (project 아래)
    -- 주의: root folder 아래 최대 5개 sub folder만 생성 가능
    -- 최대 구조: root(1) + folder1~5(5) + module(1) + workstream(1) + project(0~1) + initiative(1) = 최대 10개 레벨
    -- 각 ID 최대 19자 + 슬래시 = 20자, 10개 레벨 = 최대 200자 (여유 포함 300자)
    -- 경로 파싱 규칙: folder_depth를 이용하여 경로에서 각 노드 타입을 구분
    --   1. 앞의 folder_depth개는 폴더들 (root_folder + sub folders)
    --   2. folder_depth + 1번째: module
    --   3. folder_depth + 2번째: workstream
    --   4. folder_depth + 3번째: project (옵션) 또는 initiative (project 없을 때)
    --   5. folder_depth + 4번째: initiative (project 있을 때만)
    --   예: folder_depth=3, 경로=/1/23/20/17/11/8 (총 6개)인 경우
    --      [1,23,20]=폴더들, [17]=module, [11]=workstream, [8]=initiative (project 없음)
    --   예: folder_depth=2, 경로=/1/2/10/20/30/40 (총 7개)인 경우
    --      [1,2]=폴더들, [10]=module, [20]=workstream, [30]=project, [40]=initiative
    hierarchy_path VARCHAR(300) NULL COMMENT '전체 계층 경로 (노드 ID만 포함): /root_folder/folder1/.../folder_n/module/workstream/project/initiative',
    hierarchy_path_hash BIGINT NULL COMMENT '경로 해시값 (CRC32 또는 MD5 해시의 일부)',
    folder_depth TINYINT NULL COMMENT '폴더 깊이 (root_folder=1, folder1=2, ..., folder_n=n+1)',
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    FOREIGN KEY (creator_id) REFERENCES users(id),
    FOREIGN KEY (gate_level) REFERENCES common_measure_status(status_code),
    FOREIGN KEY (measure_type_id) REFERENCES common_measure_type(id),
    FOREIGN KEY (legal_entity_id) REFERENCES common_legal_entities(id),
    FOREIGN KEY (cost_center_id) REFERENCES common_cost_centers(id),
    FOREIGN KEY (oh_account_id) REFERENCES common_oh_accounts(id),
    FOREIGN KEY (module_id) REFERENCES node_modules(id) ON DELETE CASCADE,
    FOREIGN KEY (workstream_id) REFERENCES node_workstreams(id) ON DELETE CASCADE,
    FOREIGN KEY (project_id) REFERENCES node_projects(id) ON DELETE CASCADE,
    FOREIGN KEY (initiative_id) REFERENCES node_initiatives(id) ON DELETE CASCADE,
    FOREIGN KEY (pmo_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (controller_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (module_leader_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (root_folder_id) REFERENCES node_folders(id) ON DELETE SET NULL,
    INDEX idx_measure_id (measure_id),
    INDEX idx_creator_id (creator_id),
    INDEX idx_gate_level (gate_level),
    INDEX idx_measure_type_id (measure_type_id),
    INDEX idx_legal_entity_id (legal_entity_id),
    INDEX idx_cost_center_id (cost_center_id),
    INDEX idx_oh_account_id (oh_account_id),
    INDEX idx_frequency (frequency),
    INDEX idx_module_id (module_id),
    INDEX idx_workstream_id (workstream_id),
    INDEX idx_project_id (project_id),
    INDEX idx_initiative_id (initiative_id),
    INDEX idx_pmo_id (pmo_id),
    INDEX idx_controller_id (controller_id),
    INDEX idx_module_leader_id (module_leader_id),
    INDEX idx_root_folder_id (root_folder_id),
    -- 성능 최적화: 부모 노드별 Measure 조회 최적화
    INDEX idx_module_use_yn (module_id, use_yn),
    INDEX idx_workstream_use_yn (workstream_id, use_yn),
    INDEX idx_project_use_yn (project_id, use_yn),
    INDEX idx_initiative_use_yn (initiative_id, use_yn),
    -- 성능 최적화: gate_level 기반 조회 최적화
    INDEX idx_gate_level_use_yn (gate_level, use_yn),
    -- 성능 최적화: 계층 경로 관련 인덱스
    -- 주의: MariaDB prefix 인덱스는 최대 3072 bytes (UTF8MB4 기준 약 768 characters)
    -- root folder 아래 최대 5개 sub folder만 생성 가능하므로 300자로 충분
    INDEX idx_hierarchy_path_prefix (hierarchy_path(300)) COMMENT '경로 prefix 검색용 (상위 폴더 검색 최적화, 미래 사용 가능)',
    INDEX idx_hierarchy_path_hash (hierarchy_path_hash) COMMENT '경로 해시 검색용 (미래 사용 가능)',
    INDEX idx_folder_depth (folder_depth) COMMENT '폴더 깊이 검색용',
    -- 성능 최적화: 복합 인덱스 (자주 사용되는 조합)
    -- 주의: hierarchy_path_hash 관련 인덱스는 현재 코드에서 사용되지 않지만, 
    --       미래에 중간 폴더 검색 기능 추가 시 사용 가능하므로 유지
    INDEX idx_path_hash_use_yn (hierarchy_path_hash, use_yn) COMMENT '경로 해시 + 사용 여부 (미래 사용 가능)',
    INDEX idx_root_folder_use_yn (root_folder_id, use_yn) COMMENT '루트 폴더 + 사용 여부',
    INDEX idx_root_folder_gate_level (root_folder_id, gate_level, use_yn) COMMENT '루트 폴더 + Gate Level + 사용 여부',
    INDEX idx_root_folder_creator (root_folder_id, creator_id, use_yn) COMMENT '루트 폴더 + 생성자 + 사용 여부',
    INDEX idx_root_folder_gate_use (root_folder_id, gate_level, use_yn, registered_date DESC) COMMENT '루트 폴더 + Gate Level + 사용 여부 + 등록일',
    -- module_id, workstream_id, project_id, initiative_id 중 정확히 하나만 있어야 함
    CHECK (
        (module_id IS NOT NULL AND workstream_id IS NULL AND project_id IS NULL AND initiative_id IS NULL) OR
        (module_id IS NULL AND workstream_id IS NOT NULL AND project_id IS NULL AND initiative_id IS NULL) OR
        (module_id IS NULL AND workstream_id IS NULL AND project_id IS NOT NULL AND initiative_id IS NULL) OR
        (module_id IS NULL AND workstream_id IS NULL AND project_id IS NULL AND initiative_id IS NOT NULL)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 승인 관리 테이블 (재설계된 구조)
-- =====================================================

-- 21. gate_requests 테이블 (승인 요청 사건)
CREATE TABLE IF NOT EXISTS gate_requests (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    measure_id BIGINT NOT NULL COMMENT 'Measure ID',
    from_gate_code TINYINT UNSIGNED NOT NULL COMMENT '시작 Gate 코드 (예: 0 = IL0)',
    to_gate_code TINYINT UNSIGNED NOT NULL COMMENT '목표 Gate 코드 (예: 1 = IL1)',
    request_round TINYINT NOT NULL DEFAULT 1 COMMENT '요청 차수 (반려 후 재상신 시 증가)',
    request_status_code INT NOT NULL COMMENT '요청 상태 코드 (common_gate_request_status 참조)',
    requester_id VARCHAR(255) NOT NULL COMMENT '승인 요청자 ID',
    submitted_date DATETIME NOT NULL COMMENT '승인 요청 날짜',
    approved_date DATETIME NULL COMMENT '모든 승인 완료 날짜',
    rejected_date DATETIME NULL COMMENT '반려 날짜',
    cancelled_date DATETIME NULL COMMENT '취소 날짜',
    comment TEXT NULL COMMENT '요청 코멘트',
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 날짜',
    modified_date DATETIME NULL COMMENT '수정 날짜',
    FOREIGN KEY (measure_id) REFERENCES node_measures(id) ON DELETE CASCADE,
    FOREIGN KEY (requester_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (request_status_code) REFERENCES common_gate_request_status(status_code),
    INDEX idx_measure_id (measure_id),
    INDEX idx_from_to_gate_code (from_gate_code, to_gate_code),
    INDEX idx_request_status (request_status_code),
    INDEX idx_submitted_date (submitted_date),
    INDEX idx_gate_request_measure_status (measure_id, request_status_code, submitted_date DESC),
    INDEX idx_requester_date (requester_id, registered_date DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='승인 요청 사건';

-- UNIQUE KEY는 별도로 추가 (CREATE TABLE 후)
ALTER TABLE gate_requests ADD UNIQUE KEY uk_measure_round (measure_id, from_gate_code, to_gate_code, request_round);

-- 22. gate_approvers 테이블 (개별 승인자 행위)
CREATE TABLE IF NOT EXISTS gate_approvers (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    gate_request_id BIGINT NOT NULL COMMENT 'Gate Request ID',
    approver_id VARCHAR(255) NOT NULL COMMENT '승인자 ID',
    approver_type_id INT NOT NULL COMMENT '승인자 타입 ID (common_user_permissions.permission_code 참조)',
    approval_status_code INT NOT NULL DEFAULT 0 COMMENT '승인 상태 (0: PENDING, 1: APPROVED, 2: REJECTED)',
    approval_order INT NOT NULL DEFAULT 1 COMMENT '승인 순서 (순차 승인 시 사용)',
    requested_date DATETIME NULL COMMENT '승인 요청 받은 날짜',
    approved_date DATETIME NULL COMMENT '승인 완료 날짜',
    rejected_date DATETIME NULL COMMENT '반려 날짜',
    comment TEXT NULL COMMENT '승인/반려 코멘트',
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 날짜',
    modified_date DATETIME NULL COMMENT '수정 날짜',
    FOREIGN KEY (gate_request_id) REFERENCES gate_requests(id) ON DELETE CASCADE,
    FOREIGN KEY (approver_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (approver_type_id) REFERENCES common_user_permissions(permission_code),
    FOREIGN KEY (approval_status_code) REFERENCES common_gate_approver_status(status_code),
    INDEX idx_gate_request_id (gate_request_id),
    INDEX idx_approver_id (approver_id),
    INDEX idx_approver_type_id (approver_type_id),
    INDEX idx_approval_status (approval_status_code),
    INDEX idx_approval_order (approval_order),
    INDEX idx_gate_approver_request_status (gate_request_id, approval_status_code),
    INDEX idx_gate_approver_pending (approver_id, approval_status_code, requested_date DESC),
    -- 성능 최적화: Covering Index (GateRequestRepository.findFilteredIdsWithRowNumber 최적화)
    -- EXISTS 서브쿼리에서 테이블 Access 없이 인덱스만으로 조회 가능 (Index Only Scan)
    INDEX idx_gate_request_approver (gate_request_id, approver_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='개별 승인자 행위';

-- =====================================================
-- 기타 테이블
-- =====================================================

-- 23. potentials 테이블 (Potential - 매출증가/비용감소 정보)
-- 월별 컬럼 방식: 1년치 데이터를 1개 row로 저장
CREATE TABLE IF NOT EXISTS potentials (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    measure_id BIGINT NOT NULL COMMENT 'Measure ID',
    potential_account_id INT NOT NULL COMMENT 'Potential Account (ETC 선택 시에도 필수)',
    potential_account_name VARCHAR(200) NULL COMMENT '사용자 입력 계정명 (ETC 선택 시 사용)',
    year INT NOT NULL COMMENT '연도',
    -- 월별 목표 금액 (1~12월)
    target_amount_jan DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '1월 목표치',
    target_amount_feb DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '2월 목표치',
    target_amount_mar DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '3월 목표치',
    target_amount_apr DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '4월 목표치',
    target_amount_may DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '5월 목표치',
    target_amount_jun DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '6월 목표치',
    target_amount_jul DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '7월 목표치',
    target_amount_aug DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '8월 목표치',
    target_amount_sep DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '9월 목표치',
    target_amount_oct DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '10월 목표치',
    target_amount_nov DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '11월 목표치',
    target_amount_dec DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '12월 목표치',
    -- 월별 실적 금액 (1~12월)
    actual_amount_jan DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '1월 실적',
    actual_amount_feb DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '2월 실적',
    actual_amount_mar DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '3월 실적',
    actual_amount_apr DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '4월 실적',
    actual_amount_may DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '5월 실적',
    actual_amount_jun DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '6월 실적',
    actual_amount_jul DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '7월 실적',
    actual_amount_aug DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '8월 실적',
    actual_amount_sep DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '9월 실적',
    actual_amount_oct DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '10월 실적',
    actual_amount_nov DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '11월 실적',
    actual_amount_dec DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '12월 실적',
    input_user_id VARCHAR(255) NULL COMMENT '입력자 ID',
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    FOREIGN KEY (measure_id) REFERENCES node_measures(id) ON DELETE CASCADE,
    FOREIGN KEY (potential_account_id) REFERENCES common_potential_account(id),
    FOREIGN KEY (input_user_id) REFERENCES users(id),
    UNIQUE KEY uk_measure_category_year (measure_id, potential_account_id, year, potential_account_name),
    INDEX idx_measure_id (measure_id),
    INDEX idx_potential_account_id (potential_account_id),
    INDEX idx_year (year),
    INDEX idx_input_user_id (input_user_id),
    INDEX idx_measure_category_year (measure_id, potential_account_id, year),
    INDEX idx_measure_use_yn (measure_id, use_yn)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Potential';

-- 24. tasks 테이블 (Task)
CREATE TABLE IF NOT EXISTS tasks (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    measure_id BIGINT NOT NULL,
    sort_index INT NOT NULL DEFAULT 0 COMMENT 'Sort Index',
    task_id VARCHAR(50) NULL COMMENT 'Task ID',
    task_name VARCHAR(200) NOT NULL COMMENT 'Task',
    status_id INT NULL COMMENT 'Status ID (common_task_status 참조)',
    responsible VARCHAR(100) NULL COMMENT 'Responsible',
    plan_start_date DATE NULL COMMENT 'Plan Start',
    plan_end_date DATE NULL COMMENT 'Plan End',
    actual_start_date DATE NULL COMMENT 'Actual/FC Start',
    actual_end_date DATE NULL COMMENT 'Actual/FC End',
    difference_days INT NULL COMMENT 'Difference Plan End - Act/FC End',
    traffic_light VARCHAR(20) NULL COMMENT 'Traffic Light',
    document_file_path VARCHAR(500) NULL COMMENT 'Document',
    document_file_name VARCHAR(255) NULL COMMENT 'Document',
    description TEXT NULL COMMENT 'Description',
    use_yn BOOLEAN NOT NULL DEFAULT TRUE,
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_date DATETIME NULL,
    FOREIGN KEY (measure_id) REFERENCES node_measures(id) ON DELETE CASCADE,
    FOREIGN KEY (status_id) REFERENCES common_task_status(id),
    INDEX idx_measure_id (measure_id),
    INDEX idx_sort_index (sort_index),
    INDEX idx_status_id (status_id),
    INDEX idx_task_id (task_id),
    INDEX idx_responsible (responsible),
    INDEX idx_measure_use_yn (measure_id, use_yn)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Task';

-- 25. notices 테이블 (공지사항)
CREATE TABLE IF NOT EXISTS notices (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL COMMENT '제목',
    content TEXT NOT NULL COMMENT '내용',
    author_id VARCHAR(255) NOT NULL COMMENT '작성자 ID',
    start_date DATE NOT NULL COMMENT '시작일',
    end_date DATE NOT NULL COMMENT '종료일',
    is_visible BOOLEAN NOT NULL DEFAULT TRUE COMMENT '노출 여부',
    view_to INT NULL COMMENT '공지 대상 권한 코드 (common_user_permissions.permission_code 참조, NULL이면 전체 대상)',
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성날짜',
    modified_date DATETIME NULL COMMENT '수정날짜',
    FOREIGN KEY (author_id) REFERENCES users(id),
    FOREIGN KEY (view_to) REFERENCES common_user_permissions(permission_code),
    INDEX idx_author_id (author_id),
    INDEX idx_start_date (start_date),
    INDEX idx_end_date (end_date),
    INDEX idx_registered_date (registered_date),
    INDEX idx_view_to (view_to),
    INDEX idx_visible_registered (is_visible, registered_date DESC),
    INDEX idx_active_notices (is_visible, start_date, end_date, registered_date DESC),
    INDEX idx_view_to_active (view_to, is_visible, start_date, end_date, registered_date DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 26. faqs 테이블 (FAQ)
CREATE TABLE IF NOT EXISTS faqs (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    question VARCHAR(500) NOT NULL COMMENT '질문',
    answer TEXT NOT NULL COMMENT '답변',
    category VARCHAR(100) NULL COMMENT '카테고리',
    author_id VARCHAR(255) NOT NULL COMMENT '작성자 ID',
    view_count INT NOT NULL DEFAULT 0 COMMENT '조회수',
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성날짜',
    modified_date DATETIME NULL COMMENT '수정날짜',
    FOREIGN KEY (author_id) REFERENCES users(id),
    INDEX idx_author_id (author_id),
    INDEX idx_category (category),
    INDEX idx_registered_date (registered_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 27. qnas 테이블 (Q&A 게시판)
CREATE TABLE IF NOT EXISTS qnas (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL COMMENT '제목',
    question TEXT NOT NULL COMMENT '질문 내용',
    answer TEXT NULL COMMENT '답변 내용',
    questioner_id VARCHAR(255) NOT NULL COMMENT '질문자 ID',
    answerer_id VARCHAR(255) NULL COMMENT '답변자 ID',
    category VARCHAR(100) NULL COMMENT '카테고리',
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING' COMMENT '상태',
    view_count INT NOT NULL DEFAULT 0 COMMENT '조회수',
    registered_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성날짜',
    modified_date DATETIME NULL COMMENT '수정날짜',
    answered_date DATETIME NULL COMMENT '답변일',
    FOREIGN KEY (questioner_id) REFERENCES users(id),
    FOREIGN KEY (answerer_id) REFERENCES users(id),
    INDEX idx_questioner_id (questioner_id),
    INDEX idx_answerer_id (answerer_id),
    INDEX idx_category (category),
    INDEX idx_status (status),
    INDEX idx_registered_date (registered_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Bookmarks 테이블
CREATE TABLE IF NOT EXISTS bookmarks (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL COMMENT '사용자 ID',
    bookmark_id VARCHAR(255) NULL COMMENT '프론트엔드 ID (tab-menuId)',
    name VARCHAR(255) NULL COMMENT '북마크 이름',
    tab VARCHAR(255) NULL COMMENT '탭 정보',
    path VARCHAR(255) NULL COMMENT '경로',
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 공통코드 초기 데이터 삽입
-- =====================================================

-- 1. common_user_permissions 초기 데이터
INSERT INTO common_user_permissions (permission_code, permission_name, description, registered_date) VALUES
(0, 'MEASURE_OWNER', 'Measure Owner', NOW()),
(1, 'CONTROLLER', 'Controller', NOW()),
(2, 'MODULE_LEADER', 'Module Leader', NOW()),
(3, 'PMO', 'PMO', NOW()),
(4, 'BOARD_COACH', 'Board Coach', NOW()),
(5, 'ADM', 'Administrator', NOW())
ON DUPLICATE KEY UPDATE permission_name = VALUES(permission_name), description = VALUES(description), registered_date = VALUES(registered_date);

-- 2. users 초기 데이터 (각 권한별로 3명씩)
INSERT INTO users (id, password, name, email, company, department, permission_code, use_yn) VALUES
-- MEASURE_OWNER (permission_code: 0)
('measure1', '1', 'Measure Owner 1', 'measure1@lgwinx.com', 'LG Electronics', 'IT Department', 0, TRUE),
('measure2', '1', 'Measure Owner 2', 'measure2@lgwinx.com', 'LG Electronics', 'IT Department', 0, TRUE),
('measure3', '1', 'Measure Owner 3', 'measure3@lgwinx.com', 'LG Electronics', 'IT Department', 0, TRUE),
-- CONTROLLER (permission_code: 1)
('controller1', '1', 'Controller 1', 'controller1@lgwinx.com', 'LG Electronics', 'IT Department', 1, TRUE),
('controller2', '1', 'Controller 2', 'controller2@lgwinx.com', 'LG Electronics', 'IT Department', 1, TRUE),
('controller3', '1', 'Controller 3', 'controller3@lgwinx.com', 'LG Electronics', 'IT Department', 1, TRUE),
-- MODULE_LEADER (permission_code: 2)
('module1', '1', 'Module Leader 1', 'module1@lgwinx.com', 'LG Electronics', 'IT Department', 2, TRUE),
('module2', '1', 'Module Leader 2', 'module2@lgwinx.com', 'LG Electronics', 'IT Department', 2, TRUE),
('module3', '1', 'Module Leader 3', 'module3@lgwinx.com', 'LG Electronics', 'IT Department', 2, TRUE),
-- PMO (permission_code: 3)
('pmo1', '1', 'PMO 1', 'pmo1@lgwinx.com', 'LG Electronics', 'IT Department', 3, TRUE),
('pmo2', '1', 'PMO 2', 'pmo2@lgwinx.com', 'LG Electronics', 'IT Department', 3, TRUE),
('pmo3', '1', 'PMO 3', 'pmo3@lgwinx.com', 'LG Electronics', 'IT Department', 3, TRUE),
-- BOARD_COACH (permission_code: 4)
('board1', '1', 'Board Coach 1', 'board1@lgwinx.com', 'LG Electronics', 'IT Department', 4, TRUE),
('board2', '1', 'Board Coach 2', 'board2@lgwinx.com', 'LG Electronics', 'IT Department', 4, TRUE),
('board3', '1', 'Board Coach 3', 'board3@lgwinx.com', 'LG Electronics', 'IT Department', 4, TRUE),
-- ADM (permission_code: 5)
('admin', '1', 'Administrator', 'admin@lgwinx.com', 'LG Electronics', 'IT Department', 5, TRUE)
ON DUPLICATE KEY UPDATE password = VALUES(password), email = VALUES(email), company = VALUES(company), department = VALUES(department), permission_code = VALUES(permission_code), use_yn = VALUES(use_yn);

-- 3. common_measure_type 초기 데이터
INSERT INTO common_measure_type (category_code, category_name, sort_order, use_yn) VALUES
('CLAIM_CARRY_COST', 'Claim for Carry cost', 1, TRUE),
('CLAIM_OVERHEAD', 'Claim for Overhead', 2, TRUE),
('CLAIM_OTHERS', 'Claim for Others', 3, TRUE),
('CLAIM_MOLD', 'Claim for Mold', 4, TRUE),
('CLAIM_INVENTORY', 'Claim for Inventory', 5, TRUE),
('CLAIM_MATERIAL_COST_ESCALATION', 'Claim for Material Cost Escalation', 6, TRUE),
('CLAIM_CAPEX', 'Claim for CAPEX', 7, TRUE),
('CLAIM_SUPPLIER_COMPENSATION', 'Claim for Supplier Compensation', 8, TRUE),
('VAVE_DESIGN_CHANGE', 'VAVE-Design Change', 9, TRUE),
('VAVE_MANUFACTURING_REDUCTION', 'VAVE-Manufacturing Reduction', 10, TRUE),
('VAVE_OPTIMIZATION_MATERIAL', 'VAVE-Optimization Material', 11, TRUE),
('VAVE_UNIT_COST_REDUCTION', 'VAVE-Unit Cost Reduction', 12, TRUE),
('VAVE_SUPPLIER_CHANGE', 'VAVE-Supplier Change', 13, TRUE),
('UNIT_COST_REDUCTION', 'Unit Cost Reduction', 14, TRUE),
('SUPPLIER_COMPENSATION_NEGOTIATION', 'Supplier Compensation Negotiation', 15, TRUE),
('PROCESS_IMPROVEMENT', 'Process Improvement', 16, TRUE),
('HEADCOUNT_OPTIMIZATION_OUTSOURCING', 'Headcount Optimization / Outsourcing', 17, TRUE),
('EXPENSE_MINIMIZATION', 'Expense Minimization', 18, TRUE),
('OTHERS', 'Others', 19, TRUE)
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name);

-- 4. common_cost_centers 초기 데이터
INSERT INTO common_cost_centers (cost_center_code, cost_center_name, sort_order, use_yn) VALUES
('NOT_APPLICABLE', 'Not applicable', 0, TRUE),
('LGMPK_PE_DEV_PM', 'LGMPK PE Development/PM Division', 1, TRUE),
('LGMPK_MOTOR_DEV_PM', 'LGMPK Motor Development/PM Division', 2, TRUE),
('LGMPK_COO_OTHER', 'LGMPK COO Other Department', 3, TRUE),
('LGMPK_PURCHASING', 'LGMPK Purchasing Division', 4, TRUE),
('LGMPK_QUALITY', 'LGMPK Quality Management Division', 5, TRUE),
('LGMPK_INCHEON_PROD', 'LGMPK Incheon Production Department', 6, TRUE),
('LGMPK_ME', 'LGMPK ME Department', 7, TRUE),
('LGMPK_SALES', 'LGMPK Sales Division', 8, TRUE),
('LGMPK_BUSINESS_MGMT', 'LGMPK Business Management Division', 9, TRUE),
('LGMPK_HR_SUPPORT', 'LGMPK HR/Support Division', 10, TRUE),
('LGMPK_PRODUCT_STRATEGIC', 'LGMPK Product/ Strategic Planning Department', 11, TRUE),
('LGMPK_SAFETY_ENV', 'LGMPK Safety / Environment Department', 12, TRUE),
('LGMPK_BEV3_TDR', 'LGMPK BEV3 Profitability Improvement TDR', 13, TRUE),
('LGMNP', 'LGMNP', 14, TRUE),
('LGMPM', 'LGMPM', 15, TRUE),
('LGMPU', 'LGMPU', 16, TRUE),
('LGMHP', 'LGMHP', 17, TRUE)
ON DUPLICATE KEY UPDATE cost_center_name = VALUES(cost_center_name);

-- 5. common_legal_entities 초기 데이터
INSERT INTO common_legal_entities (legal_entity_code, legal_entity_name, sort_order, use_yn) VALUES
('NOT_APPLICABLE', 'Not applicable', 0, TRUE),
('LGMPK', 'LGMPK', 1, TRUE),
('LGMNP', 'LGM NP', 2, TRUE),
('LGMPM', 'LGMPM', 3, TRUE),
('LGMPU', 'LGMPU', 4, TRUE),
('LGMHP', 'LGMHP', 5, TRUE)
ON DUPLICATE KEY UPDATE legal_entity_name = VALUES(legal_entity_name);

-- 6. common_oh_accounts 초기 데이터
INSERT INTO common_oh_accounts (oh_account_code, account_number, oh_account_name, sort_order, use_yn) VALUES
('NOT_APPLICABLE', NULL, 'Not applicable', 0, TRUE),
('SALE_OF_GOODS', '01', 'Sale of Goods', 1, TRUE),
('OTHER_SALES', '02', 'Other Sales', 2, TRUE),
('MATERIAL_COST', '03', 'MaterialCost', 3, TRUE),
('QUALITY', '04', 'Quality', 4, TRUE),
('LOGISTICS', '05', 'Logistics', 5, TRUE),
('AD_PROMOTION_V', '06', 'Ad&Promotion(V)', 6, TRUE),
('COMMISSION_CHARGE_V', '07', 'Commission&Charge(V)', 7, TRUE),
('CONSUMABLE_SUPPLIES', '08', 'ConsumableSupplies', 8, TRUE),
('UTILITY', '09', 'Utility', 9, TRUE),
('OTHERS_V', '10', 'Others(V)', 10, TRUE),
('LABOR', '11', 'Labor', 11, TRUE),
('RD', '12', 'R&D', 12, TRUE),
('DA', '13', 'D&A', 13, TRUE),
('AD_PROMOTION_F', '14', 'Ad&Promotion(F)', 14, TRUE),
('COMMISSION_CHARGE_F', '15', 'Commission&Charge(F)', 15, TRUE),
('TRAVEL', '16', 'Travel', 16, TRUE),
('RENT', '17', 'Rent', 17, TRUE),
('IT', '18', 'IT', 18, TRUE),
('TAX_DUE_F', '19', 'Tax&Due(F)', 19, TRUE),
('LEGAL_FEE', '20', 'LegalFee', 20, TRUE),
('INSURANCE_F', '21', 'Insurance(F)', 21, TRUE),
('REPAIR', '22', 'Repair', 22, TRUE),
('EDUCATION', '23', 'Education', 23, TRUE),
('LOSS_VALUATION_INVENTORY', '24', 'LossonValuationofInventory', 24, TRUE),
('COMPENSATION_COST', '25', 'CompensationCost', 25, TRUE),
('OTHERS_F', '26', 'Others(F)', 26, TRUE)
ON DUPLICATE KEY UPDATE oh_account_name = VALUES(oh_account_name);

-- 7. common_frequencies 초기 데이터
INSERT INTO common_frequencies (frequency_code, frequency_name, sort_order, use_yn) VALUES
('ONCE', 'Once', 1, TRUE),
('CONTINUOUS', 'Continuous', 2, TRUE)
ON DUPLICATE KEY UPDATE frequency_name = VALUES(frequency_name);

-- 8. common_measure_status 초기 데이터
INSERT INTO common_measure_status (status_code, levelup_action_name, gate_level_name, description, registered_date) VALUES
(0, 'STARTED', 'IL0', '시작됨 - Measure 생성 시 자동 설정', NOW()),
(1, 'IDENTIFICATION', 'IL1', '식별 - GATE 단계', NOW()),
(2, 'DETAILING', 'IL2', '상세화 - GATE 단계', NOW()),
(3, 'IMPLEMENTATION', 'IL3', '구현 - GATE 단계', NOW()),
(4, 'REALIZATION', 'IL4', '실현 - GATE 단계', NOW())
ON DUPLICATE KEY UPDATE levelup_action_name = VALUES(levelup_action_name), gate_level_name = VALUES(gate_level_name), description = VALUES(description), registered_date = VALUES(registered_date);

-- 9. common_gate_request_status 초기 데이터 (재설계된 승인 관리)
INSERT INTO common_gate_request_status (status_code, status_name, description, registered_date) VALUES
(0, 'SUBMITTED', '승인 요청됨', NOW()),
(1, 'IN_PROGRESS', '승인 진행 중', NOW()),
(2, 'APPROVED', '모든 승인 완료', NOW()),
(3, 'REJECTED', '반려됨', NOW()),
(4, 'CANCELLED', '승인 요청 취소됨', NOW())
ON DUPLICATE KEY UPDATE status_name = VALUES(status_name), description = VALUES(description), registered_date = VALUES(registered_date);

-- 12. common_gate_approver_status 초기 데이터
-- 개별 승인자 승인 상태:
-- 0: PENDING (승인 대기 중) - 사용자 프로세스의 'IDLE'에 해당
-- 1: APPROVED (승인 완료)
-- 2: REJECTED (반려)
-- 3: CANCELLED (승인요청자가 취소한 경우)
INSERT INTO common_gate_approver_status (status_code, status_name, description, registered_date) VALUES
(0, 'PENDING', '승인 대기 중', NOW()),
(1, 'APPROVED', '승인 완료', NOW()),
(2, 'REJECTED', '반려', NOW()),
(3, 'CANCELLED', '승인요청자가 취소한 경우', NOW())
ON DUPLICATE KEY UPDATE status_name = VALUES(status_name), description = VALUES(description), registered_date = VALUES(registered_date);

-- 13. common_potential_account 초기 데이터
-- Excel 구조에 따른 2단계 계층 구조 (Account Level1 = 주계정, Account Level2 = 부계정)

-- Level 1: 주계정 (parent_category_id = NULL)
INSERT INTO common_potential_account (id, parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn) VALUES
(1, NULL, 'SALES', '매출', 'Sales', 1, TRUE),
(2, NULL, 'MATERIAL_COST', '재료비', 'Material Cost', 2, TRUE),
(3, NULL, 'VARIABLE_OH', '변동O/H', 'Variable OH', 3, TRUE),
(4, NULL, 'FIXED_OH', '고정O/H', 'Fixed OH', 4, TRUE),
(5, NULL, 'NON_OPERATING_PROFIT', '영업외이익', 'Non-Operating Profit', 5, TRUE),
(99, NULL, 'ETC', 'ETC', 'ETC', 99, TRUE)
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

-- Level 2: 부계정 - Sales (매출) 하위 항목
INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'FINISHED_GOODS_SALES', '제상품매출', 'Finished Goods/Merchandise Sales', 1, TRUE FROM common_potential_account WHERE category_code = 'SALES'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'SALES_DEDUCTION', '매출차감', 'Sales Deduction', 2, TRUE FROM common_potential_account WHERE category_code = 'SALES'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'PART_OTHER_SALES', '부품/기타매출', 'Part/Other Sales', 3, TRUE FROM common_potential_account WHERE category_code = 'SALES'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'OTHERS_SALES', '매출(기타)', 'Others(Sales)', 4, TRUE FROM common_potential_account WHERE category_code = 'SALES'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

-- Level 2: 부계정 - Material Cost (재료비) 하위 항목
INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'MATERIAL_COST_SUB', '재료비', 'Material Cost', 1, TRUE FROM common_potential_account WHERE category_code = 'MATERIAL_COST'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

-- Level 2: 부계정 - Variable OH (변동O/H) 하위 항목
INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'AD_PROMOTION_V', '광고판촉비(변동)', 'Ad & Promotion (V)', 1, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'LABOR_V', '인건비(변동)', 'Labor(V)', 2, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'LOGISTICS_V', '물류비(변동)', 'Logistics(V)', 3, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'QUALITY_V', '품질(변동)', 'Quality(V)', 4, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'COMMISSION_CHARGE_V', '지급수수료(변동)', 'Commission & Charge (V)', 5, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'MFG_ROYALTY_V', '로열티(변동)', 'Manufacturing Royalty(V)', 6, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'CONSUMABLE_SUPPLIES_V', '소모품비(변동)', 'Consumable Supplies(V)', 7, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'TAX_DUE_V', '세금과공과(변동)', 'Tax & Due(V)', 8, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'UTILITY_V', '수도광열비(변동)', 'Utility(V)', 9, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'INSURANCE_V', '보험료(변동)', 'Insurance(V)', 10, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'REPAIR_V', '수선비(변동)', 'Repair(V)', 11, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'BAD_DEBT_V', '대손상각비(변동)', 'Bad Debt(V)', 12, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'OTHERS_V', '기타(변동)', 'Others(V)', 13, TRUE FROM common_potential_account WHERE category_code = 'VARIABLE_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

-- Level 2: 부계정 - Fixed OH (고정O/H) 하위 항목
INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'AD_PROMOTION_F', '광고판촉비(고정)', 'Ad & Promotion(F)', 1, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'RND_F', 'R&D(고정)', 'R&D(F)', 2, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'LABOR_F', '인건비(고정)', 'Labor(F)', 3, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'LOGISTICS_F', '물류비(고정)', 'Logistics(F)', 4, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'QUALITY_F', '품질(고정)', 'Quality(F)', 5, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'COMMISSION_CHARGE_F', '지급수수료(고정)', 'Commission & Charge(F)', 6, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'DA_F', '감가상각비(고정)', 'Depreciation & Amortization(F)', 7, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'MFG_ROYALTY_F', '로열티(고정)', 'Manufacturing Royalty(F)', 8, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'CONSUMABLE_SUPPLIES_F', '소모품비(고정)', 'Consumable Supplies (F)', 9, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'RENT_F', '임차료(고정)', 'Rent(F)', 10, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'TAX_DUE_F', '세금과공과(고정)', 'Tax & Due(F)', 11, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'IT_F', 'IT(고정)', 'IT(F)', 12, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'LEGAL_FEE_F', '법무비(고정)', 'Legal Fee(F)', 13, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'TRAVEL_F', '출장비(고정)', 'Travel(F)', 14, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'BUSINESS_PROMOTION_F', '활동비(고정)', 'Business Promotion Expense(F)', 15, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'UTILITY_F', '수도광열비(고정)', 'Utility(F)', 16, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'INSURANCE_F', '보험료(고정)', 'Insurance(F)', 17, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'REPAIR_F', '수선비(고정)', 'Repair(F)', 18, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'COMMUNICATION_F', '통신비(고정)', 'Communication(F)', 19, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'SAMPLE_F', '견본비(고정)', 'Sample(F)', 20, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'EDUCATION_F', '교육비(고정)', 'Education(F)', 21, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'BAD_DEBT_F', '대손상각비(고정)', 'Bad Debt(F)', 22, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'INVENTORY_WASTE_F', '재고폐기(고정)', 'Inventory Waste(F)', 23, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'VALUATION_INVENTORY_F', '재고평가감(고정)', 'Valuation of Inventory(F)', 24, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'OTHERS_F', '기타(고정)', 'Others(F)', 25, TRUE FROM common_potential_account WHERE category_code = 'FIXED_OH'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

-- Level 2: 부계정 - Non-Operating Profit (영업외이익) 하위 항목
INSERT INTO common_potential_account (parent_category_id, category_code, category_name, category_name_en, sort_order, use_yn)
SELECT id, 'NON_OPERATING_PROFIT_SUB', '영업외이익', 'Non-Operating Profit', 1, TRUE FROM common_potential_account WHERE category_code = 'NON_OPERATING_PROFIT'
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), category_name_en = VALUES(category_name_en);

-- 14. common_task_status 초기 데이터
INSERT INTO common_task_status (status_code, status_name, description, registered_date) VALUES
('NOT_STARTED', 'Not Started', '시작 전', NOW()),
('IN_PROGRESS', 'In Progress', '진행 중', NOW()),
('COMPLETED', 'Completed', '완료', NOW())
ON DUPLICATE KEY UPDATE status_name = VALUES(status_name), description = VALUES(description), registered_date = VALUES(registered_date);

-- 15. common_profit_recognition_timing 초기 데이터 (수익반영시점)
INSERT INTO common_profit_recognition_timing (timing_code, timing_name, sort_order, use_yn) VALUES
('CONTRACT_BASED', '계약기준', 1, TRUE),
('ACTUAL_BASED', '실적기준', 2, TRUE)
ON DUPLICATE KEY UPDATE timing_name = VALUES(timing_name), sort_order = VALUES(sort_order), use_yn = VALUES(use_yn);

-- 16. common_yoy_profit_improvement 초기 데이터 (전년비 수익개선)
INSERT INTO common_yoy_profit_improvement (improvement_code, improvement_name, sort_order, use_yn) VALUES
('YES', '있음', 1, TRUE),
('NO', '없음', 2, TRUE)
ON DUPLICATE KEY UPDATE improvement_name = VALUES(improvement_name), sort_order = VALUES(sort_order), use_yn = VALUES(use_yn);

-- 17. common_business_plan_reflection 초기 데이터 (사업계획 반영유무)
INSERT INTO common_business_plan_reflection (reflection_code, reflection_name, sort_order, use_yn) VALUES
('INCLUDED', '포함', 1, TRUE),
('NOT_INCLUDED', '미포함', 2, TRUE)
ON DUPLICATE KEY UPDATE reflection_name = VALUES(reflection_name), sort_order = VALUES(sort_order), use_yn = VALUES(use_yn);

-- =====================================================
-- 최상위 폴더 초기 데이터
-- =====================================================

-- 15. node_folders 최상위 폴더 초기 데이터 (level 1)
INSERT INTO node_folders (name, description, parent_folder_id, level, sort_order, use_yn, registered_date, root_folder_id, folder_path, folder_path_hash) VALUES
('청소기 사업개선', NULL, NULL, 1, 1, TRUE, NOW(), NULL, NULL, NULL),
('LG마그나 사업개선', NULL, NULL, 1, 2, TRUE, NOW(), NULL, NULL, NULL),
('전사 고정비 효율화 Task', NULL, NULL, 1, 3, TRUE, NOW(), NULL, NULL, NULL),
('해외영업본부 판매활성화 Task', NULL, NULL, 1, 4, TRUE, NOW(), NULL, NULL, NULL),
('IT 사업개선', NULL, NULL, 1, 5, TRUE, NOW(), NULL, NULL, NULL),
('ZKW 턴어라운드', NULL, NULL, 1, 6, TRUE, NOW(), NULL, NULL, NULL),
('한계돌파 2.0', NULL, NULL, 1, 7, TRUE, NOW(), NULL, NULL, NULL),
('한계적자사업 B', NULL, NULL, 1, 8, TRUE, NOW(), NULL, NULL, NULL)
ON DUPLICATE KEY UPDATE 
    name = VALUES(name),
    description = VALUES(description),
    sort_order = VALUES(sort_order),
    use_yn = VALUES(use_yn);

-- 최상위 폴더의 root_folder_id와 folder_path 업데이트 (자기 자신을 root로 설정)
UPDATE node_folders 
SET root_folder_id = id, 
    folder_path = CONCAT('/', id),
    folder_path_hash = CRC32(CONCAT('/', id))
WHERE parent_folder_id IS NULL;

-- =====================================================
-- Audit Log 테이블 (변경 이력 추적)
-- =====================================================
CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    table_name VARCHAR(100) NOT NULL COMMENT '수정된 테이블명',
    table_description VARCHAR(200) NULL COMMENT '테이블 설명 (테이블 코멘트)',
    record_id BIGINT NOT NULL COMMENT '수정된 레코드의 ID',
    column_name VARCHAR(100) NOT NULL COMMENT '수정된 컬럼명',
    column_description VARCHAR(200) NULL COMMENT '컬럼 설명 (컬럼 코멘트)',
    old_value TEXT NULL COMMENT '수정 전 값',
    new_value TEXT NULL COMMENT '수정 후 값',
    operation_type VARCHAR(20) NOT NULL COMMENT '작업 유형: INSERT, UPDATE, DELETE',
    changed_by VARCHAR(255) NULL COMMENT '변경한 사용자 ID',
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '변경 일시',
    ip_address VARCHAR(50) NULL COMMENT '요청 IP 주소',
    user_agent VARCHAR(500) NULL COMMENT '사용자 에이전트',
    INDEX idx_table_record (table_name, record_id),
    INDEX idx_changed_at (changed_at),
    INDEX idx_changed_by (changed_by),
    INDEX idx_table_name (table_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
