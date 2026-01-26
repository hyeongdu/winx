-- node_folders 테이블에 is_visible 컬럼 추가
-- 사업 표시 여부 (ADMIN/PMO 제외한 권한자에게 표시할지 여부)

ALTER TABLE node_folders 
ADD COLUMN is_visible BOOLEAN NOT NULL DEFAULT TRUE 
COMMENT '사업 표시 여부 (ADMIN/PMO 제외한 권한자에게 표시할지 여부)'
AFTER use_yn;

