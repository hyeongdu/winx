-- node_initiatives 테이블에 승인권한 정보 컬럼 추가
-- node_measure와 동일한 구조로 module_leader_id, board_coach_id, pmo_id, controller_id 컬럼 추가

-- 1. 컬럼 추가
ALTER TABLE node_initiatives 
ADD COLUMN module_leader_id VARCHAR(100) NULL COMMENT 'Module Leader ID' AFTER creator_id,
ADD COLUMN board_coach_id VARCHAR(100) NULL COMMENT 'Board Coach ID' AFTER module_leader_id,
ADD COLUMN pmo_id VARCHAR(100) NULL COMMENT 'PMO 승인자 ID' AFTER board_coach_id,
ADD COLUMN controller_id VARCHAR(100) NULL COMMENT 'Controller 승인자 ID' AFTER pmo_id;

-- 2. 외래키 제약조건 추가
ALTER TABLE node_initiatives 
ADD CONSTRAINT fk_node_initiatives_module_leader_id 
    FOREIGN KEY (module_leader_id) REFERENCES users(id) ON DELETE SET NULL,
ADD CONSTRAINT fk_node_initiatives_board_coach_id 
    FOREIGN KEY (board_coach_id) REFERENCES users(id) ON DELETE SET NULL,
ADD CONSTRAINT fk_node_initiatives_pmo_id 
    FOREIGN KEY (pmo_id) REFERENCES users(id) ON DELETE SET NULL,
ADD CONSTRAINT fk_node_initiatives_controller_id 
    FOREIGN KEY (controller_id) REFERENCES users(id) ON DELETE SET NULL;

-- 3. 인덱스 추가
ALTER TABLE node_initiatives 
ADD INDEX idx_module_leader_id (module_leader_id),
ADD INDEX idx_board_coach_id (board_coach_id),
ADD INDEX idx_pmo_id (pmo_id),
ADD INDEX idx_controller_id (controller_id);

