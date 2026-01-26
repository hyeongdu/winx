-- Audit Logs 테이블에 Description 컬럼 추가
-- 테이블명과 컬럼명 대신 Description을 저장하여 가독성 향상

-- 컬럼이 이미 존재하는지 확인 후 추가
SET @exist := (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS 
               WHERE TABLE_SCHEMA = DATABASE() 
               AND TABLE_NAME = 'audit_logs' 
               AND COLUMN_NAME = 'table_description');
SET @sqlstmt := IF(@exist = 0, 
                   'ALTER TABLE audit_logs ADD COLUMN table_description VARCHAR(200) NULL COMMENT ''테이블 설명 (테이블 코멘트)''', 
                   'SELECT ''Column table_description already exists'' AS message');
PREPARE stmt FROM @sqlstmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @exist := (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS 
               WHERE TABLE_SCHEMA = DATABASE() 
               AND TABLE_NAME = 'audit_logs' 
               AND COLUMN_NAME = 'column_description');
SET @sqlstmt := IF(@exist = 0, 
                   'ALTER TABLE audit_logs ADD COLUMN column_description VARCHAR(200) NULL COMMENT ''컬럼 설명 (컬럼 코멘트)''', 
                   'SELECT ''Column column_description already exists'' AS message');
PREPARE stmt FROM @sqlstmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 기존 데이터에 대한 Description 업데이트는 애플리케이션 레벨에서 자동으로 처리됨

