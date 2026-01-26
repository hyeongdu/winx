-- node_initiatives 테이블의 승인권한 컬럼명 변경
-- controller -> controller_id
-- pmo -> pmo_id
-- board_coach -> board_coach_id
-- module_leader -> module_leader_id

-- 1. 외래키 제약조건 삭제
ALTER TABLE node_initiatives 
DROP FOREIGN KEY IF EXISTS fk_node_initiatives_module_leader,
DROP FOREIGN KEY IF EXISTS fk_node_initiatives_board_coach,
DROP FOREIGN KEY IF EXISTS fk_node_initiatives_pmo,
DROP FOREIGN KEY IF EXISTS fk_node_initiatives_controller;

-- 2. 인덱스 삭제
ALTER TABLE node_initiatives 
DROP INDEX IF EXISTS idx_module_leader,
DROP INDEX IF EXISTS idx_board_coach,
DROP INDEX IF EXISTS idx_pmo,
DROP INDEX IF EXISTS idx_controller;

-- 3. 컬럼명 변경
ALTER TABLE node_initiatives 
CHANGE COLUMN module_leader module_leader_id VARCHAR(100) NULL COMMENT 'Module Leader ID',
CHANGE COLUMN board_coach board_coach_id VARCHAR(100) NULL COMMENT 'Board Coach ID',
CHANGE COLUMN pmo pmo_id VARCHAR(100) NULL COMMENT 'PMO 승인자 ID',
CHANGE COLUMN controller controller_id VARCHAR(100) NULL COMMENT 'Controller 승인자 ID';

-- 4. 외래키 제약조건 재추가
ALTER TABLE node_initiatives 
ADD CONSTRAINT fk_node_initiatives_module_leader_id 
    FOREIGN KEY (module_leader_id) REFERENCES users(id) ON DELETE SET NULL,
ADD CONSTRAINT fk_node_initiatives_board_coach_id 
    FOREIGN KEY (board_coach_id) REFERENCES users(id) ON DELETE SET NULL,
ADD CONSTRAINT fk_node_initiatives_pmo_id 
    FOREIGN KEY (pmo_id) REFERENCES users(id) ON DELETE SET NULL,
ADD CONSTRAINT fk_node_initiatives_controller_id 
    FOREIGN KEY (controller_id) REFERENCES users(id) ON DELETE SET NULL;

-- 5. 인덱스 재추가
ALTER TABLE node_initiatives 
ADD INDEX idx_module_leader_id (module_leader_id),
ADD INDEX idx_board_coach_id (board_coach_id),
ADD INDEX idx_pmo_id (pmo_id),
ADD INDEX idx_controller_id (controller_id);

