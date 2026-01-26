-- node_folders 테이블에 controller_id, module_leader_id, board_coach_id, pmo_id 컬럼 추가
-- 기존 controller, module_leader, board_coach, pmo 컬럼 삭제 후 _id 접미사 버전으로 대체
-- 기존 pmo_id (최상위 폴더용)는 folder_pmo_id로 변경

-- 0. 기존 컬럼 삭제 (외래키 제약조건과 인덱스 먼저 삭제)
-- 외래키 제약조건 삭제 (제약조건 이름을 동적으로 찾아서 삭제)
-- module_leader 컬럼의 외래키 제약조건 삭제
SET @fk_module_leader = (
    SELECT CONSTRAINT_NAME 
    FROM information_schema.KEY_COLUMN_USAGE 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'module_leader' 
    AND REFERENCED_TABLE_NAME IS NOT NULL
    LIMIT 1
);
SET @sql_module_leader = IF(@fk_module_leader IS NOT NULL, 
    CONCAT('ALTER TABLE node_folders DROP FOREIGN KEY ', @fk_module_leader), 
    'SELECT 1');
PREPARE stmt FROM @sql_module_leader;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- board_coach 컬럼의 외래키 제약조건 삭제
SET @fk_board_coach = (
    SELECT CONSTRAINT_NAME 
    FROM information_schema.KEY_COLUMN_USAGE 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'board_coach' 
    AND REFERENCED_TABLE_NAME IS NOT NULL
    LIMIT 1
);
SET @sql_board_coach = IF(@fk_board_coach IS NOT NULL, 
    CONCAT('ALTER TABLE node_folders DROP FOREIGN KEY ', @fk_board_coach), 
    'SELECT 1');
PREPARE stmt FROM @sql_board_coach;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- controller 컬럼의 외래키 제약조건 삭제
SET @fk_controller = (
    SELECT CONSTRAINT_NAME 
    FROM information_schema.KEY_COLUMN_USAGE 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'controller' 
    AND REFERENCED_TABLE_NAME IS NOT NULL
    LIMIT 1
);
SET @sql_controller = IF(@fk_controller IS NOT NULL, 
    CONCAT('ALTER TABLE node_folders DROP FOREIGN KEY ', @fk_controller), 
    'SELECT 1');
PREPARE stmt FROM @sql_controller;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- pmo 컬럼의 외래키 제약조건 삭제
SET @fk_pmo = (
    SELECT CONSTRAINT_NAME 
    FROM information_schema.KEY_COLUMN_USAGE 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'pmo' 
    AND REFERENCED_TABLE_NAME IS NOT NULL
    LIMIT 1
);
SET @sql_pmo = IF(@fk_pmo IS NOT NULL, 
    CONCAT('ALTER TABLE node_folders DROP FOREIGN KEY ', @fk_pmo), 
    'SELECT 1');
PREPARE stmt FROM @sql_pmo;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 인덱스 삭제 (외래키 제약조건 삭제 후)
ALTER TABLE node_folders 
DROP INDEX IF EXISTS idx_module_leader,
DROP INDEX IF EXISTS idx_board_coach,
DROP INDEX IF EXISTS idx_controller,
DROP INDEX IF EXISTS idx_pmo;

-- 기존 pmo_id를 folder_pmo_id로 변경 (최상위 폴더용)
-- pmo_id가 존재하고 folder_pmo_id가 존재하지 않을 때만 변경
SET @pmo_id_exists = (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'pmo_id'
);
SET @folder_pmo_id_exists = (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'folder_pmo_id'
);
SET @sql_rename_pmo_id = IF(@pmo_id_exists > 0 AND @folder_pmo_id_exists = 0, 
    'ALTER TABLE node_folders CHANGE COLUMN pmo_id folder_pmo_id VARCHAR(255) NULL COMMENT ''PMO 담당자 ID (최상위 폴더만)''', 
    'SELECT 1');
PREPARE stmt FROM @sql_rename_pmo_id;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 기존 pmo_id 인덱스를 folder_pmo_id로 변경
SET @idx_exists = (
    SELECT COUNT(*) 
    FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND INDEX_NAME = 'idx_pmo_id'
    AND COLUMN_NAME = 'pmo_id'
);
SET @folder_pmo_id_idx_exists = (
    SELECT COUNT(*) 
    FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND INDEX_NAME = 'idx_folder_pmo_id'
);
SET @sql_rename_idx = IF(@idx_exists > 0 AND @folder_pmo_id_idx_exists = 0, 
    'ALTER TABLE node_folders DROP INDEX idx_pmo_id, ADD INDEX idx_folder_pmo_id (folder_pmo_id)', 
    'SELECT 1');
PREPARE stmt FROM @sql_rename_idx;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 컬럼 삭제
ALTER TABLE node_folders 
DROP COLUMN IF EXISTS module_leader,
DROP COLUMN IF EXISTS board_coach,
DROP COLUMN IF EXISTS controller,
DROP COLUMN IF EXISTS pmo;

-- 1. 새 컬럼 추가 (존재하지 않을 때만)
-- controller_id 컬럼 추가
SET @col_exists = (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'controller_id'
);
SET @sql_add_controller_id = IF(@col_exists = 0, 
    'ALTER TABLE node_folders ADD COLUMN controller_id VARCHAR(100) NULL COMMENT ''Controller 승인자 ID'' AFTER folder_pmo_id', 
    'SELECT 1');
PREPARE stmt FROM @sql_add_controller_id;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- module_leader_id 컬럼 추가
SET @col_exists = (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'module_leader_id'
);
SET @sql_add_module_leader_id = IF(@col_exists = 0, 
    'ALTER TABLE node_folders ADD COLUMN module_leader_id VARCHAR(100) NULL COMMENT ''Module Leader ID'' AFTER controller_id', 
    'SELECT 1');
PREPARE stmt FROM @sql_add_module_leader_id;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- board_coach_id 컬럼 추가
SET @col_exists = (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'board_coach_id'
);
SET @sql_add_board_coach_id = IF(@col_exists = 0, 
    'ALTER TABLE node_folders ADD COLUMN board_coach_id VARCHAR(100) NULL COMMENT ''Board Coach ID'' AFTER module_leader_id', 
    'SELECT 1');
PREPARE stmt FROM @sql_add_board_coach_id;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- pmo_id 컬럼 추가
SET @col_exists = (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'pmo_id'
);
SET @sql_add_pmo_id = IF(@col_exists = 0, 
    'ALTER TABLE node_folders ADD COLUMN pmo_id VARCHAR(100) NULL COMMENT ''PMO 승인자 ID'' AFTER board_coach_id', 
    'SELECT 1');
PREPARE stmt FROM @sql_add_pmo_id;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 외래키 제약조건 추가 (존재하지 않을 때만)
-- controller_id 외래키 제약조건 추가
SET @fk_exists = (
    SELECT COUNT(*) 
    FROM information_schema.KEY_COLUMN_USAGE 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'controller_id' 
    AND CONSTRAINT_NAME = 'fk_node_folders_controller_id'
);
SET @sql_add_fk_controller_id = IF(@fk_exists = 0, 
    'ALTER TABLE node_folders ADD CONSTRAINT fk_node_folders_controller_id FOREIGN KEY (controller_id) REFERENCES users(id) ON DELETE SET NULL', 
    'SELECT 1');
PREPARE stmt FROM @sql_add_fk_controller_id;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- module_leader_id 외래키 제약조건 추가
SET @fk_exists = (
    SELECT COUNT(*) 
    FROM information_schema.KEY_COLUMN_USAGE 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'module_leader_id' 
    AND CONSTRAINT_NAME = 'fk_node_folders_module_leader_id'
);
SET @sql_add_fk_module_leader_id = IF(@fk_exists = 0, 
    'ALTER TABLE node_folders ADD CONSTRAINT fk_node_folders_module_leader_id FOREIGN KEY (module_leader_id) REFERENCES users(id) ON DELETE SET NULL', 
    'SELECT 1');
PREPARE stmt FROM @sql_add_fk_module_leader_id;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- board_coach_id 외래키 제약조건 추가
SET @fk_exists = (
    SELECT COUNT(*) 
    FROM information_schema.KEY_COLUMN_USAGE 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'board_coach_id' 
    AND CONSTRAINT_NAME = 'fk_node_folders_board_coach_id'
);
SET @sql_add_fk_board_coach_id = IF(@fk_exists = 0, 
    'ALTER TABLE node_folders ADD CONSTRAINT fk_node_folders_board_coach_id FOREIGN KEY (board_coach_id) REFERENCES users(id) ON DELETE SET NULL', 
    'SELECT 1');
PREPARE stmt FROM @sql_add_fk_board_coach_id;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- pmo_id 외래키 제약조건 추가
SET @fk_exists = (
    SELECT COUNT(*) 
    FROM information_schema.KEY_COLUMN_USAGE 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'node_folders' 
    AND COLUMN_NAME = 'pmo_id' 
    AND CONSTRAINT_NAME = 'fk_node_folders_pmo_id'
);
SET @sql_add_fk_pmo_id = IF(@fk_exists = 0, 
    'ALTER TABLE node_folders ADD CONSTRAINT fk_node_folders_pmo_id FOREIGN KEY (pmo_id) REFERENCES users(id) ON DELETE SET NULL', 
    'SELECT 1');
PREPARE stmt FROM @sql_add_fk_pmo_id;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 인덱스 추가 (존재하지 않을 때만)
ALTER TABLE node_folders 
ADD INDEX IF NOT EXISTS idx_controller_id (controller_id),
ADD INDEX IF NOT EXISTS idx_module_leader_id (module_leader_id),
ADD INDEX IF NOT EXISTS idx_board_coach_id (board_coach_id),
ADD INDEX IF NOT EXISTS idx_pmo_id (pmo_id);

