package com.lge.winx.old.feature.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 테이블 및 컬럼 이름을 Description으로 변환하는 유틸리티
 * INFORMATION_SCHEMA에서 코멘트를 조회하여 매핑
 */
@Component
@RequiredArgsConstructor
public class TableColumnDescriptionUtil {

    private final JdbcTemplate jdbcTemplate;

    // 캐시를 사용하여 성능 최적화
    private final Map<String, String> tableDescriptionCache = new ConcurrentHashMap<>();
    private final Map<String, String> columnDescriptionCache = new ConcurrentHashMap<>();

    /**
     * 테이블 이름을 Description으로 변환
     */
    public String getTableDescription(String tableName) {
        if (tableName == null || tableName.isEmpty()) {
            return null;
        }

        // 캐시 확인
        if (tableDescriptionCache.containsKey(tableName)) {
            return tableDescriptionCache.get(tableName);
        }

        String description = null;
        if (jdbcTemplate != null) {
            try {
                // INFORMATION_SCHEMA에서 테이블 코멘트 조회
                String sql = "SELECT TABLE_COMMENT FROM INFORMATION_SCHEMA.TABLES " +
                            "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?";
                description = jdbcTemplate.queryForObject(sql, String.class, tableName);
                
                // 코멘트가 없거나 비어있으면 null 반환 (프론트엔드에서 원본 이름 표시)
                if (description == null || description.isEmpty()) {
                    description = null;
                }
            } catch (Exception e) {
                // 조회 실패 시 null 반환 (프론트엔드에서 원본 이름 표시)
                description = null;
            }
        } else {
            // JdbcTemplate이 없는 경우 null 반환 (프론트엔드에서 원본 이름 표시)
            description = null;
        }

        // 캐시에 저장 (null도 캐시에 저장하여 반복 조회 방지)
        tableDescriptionCache.put(tableName, description);
        return description;
    }

    /**
     * 컬럼 이름을 Description으로 변환
     */
    public String getColumnDescription(String tableName, String columnName) {
        if (tableName == null || columnName == null || 
            tableName.isEmpty() || columnName.isEmpty()) {
            return null;
        }

        String cacheKey = tableName + "." + columnName;
        
        // 캐시 확인
        if (columnDescriptionCache.containsKey(cacheKey)) {
            return columnDescriptionCache.get(cacheKey);
        }

        String description = null;
        if (jdbcTemplate != null) {
            try {
                // INFORMATION_SCHEMA에서 컬럼 코멘트 조회
                String sql = "SELECT COLUMN_COMMENT FROM INFORMATION_SCHEMA.COLUMNS " +
                            "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";
                description = jdbcTemplate.queryForObject(sql, String.class, tableName, columnName);
                
                // 코멘트가 없거나 비어있으면 null 반환 (프론트엔드에서 원본 이름 표시)
                if (description == null || description.isEmpty()) {
                    description = null;
                }
            } catch (Exception e) {
                // 조회 실패 시 null 반환 (프론트엔드에서 원본 이름 표시)
                description = null;
            }
        } else {
            // JdbcTemplate이 없는 경우 null 반환 (프론트엔드에서 원본 이름 표시)
            description = null;
        }

        // 캐시에 저장 (null도 캐시에 저장하여 반복 조회 방지)
        columnDescriptionCache.put(cacheKey, description);
        return description;
    }

    /**
     * 테이블 이름을 읽기 쉬운 형식으로 포맷팅
     */
    private String formatTableName(String tableName) {
        if (tableName == null) return null;
        
        // node_ 접두사 제거
        String formatted = tableName.replaceFirst("^node_", "");
        
        // snake_case를 공백으로 변환하고 첫 글자 대문자
        formatted = formatted.replace("_", " ");
        String[] words = formatted.split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.length() > 0) {
                result.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) {
                    result.append(word.substring(1));
                }
                result.append(" ");
            }
        }
        return result.toString().trim();
    }

    /**
     * 컬럼 이름을 읽기 쉬운 형식으로 포맷팅
     */
    private String formatColumnName(String columnName) {
        if (columnName == null) return null;
        
        // snake_case를 공백으로 변환하고 첫 글자 대문자
        String formatted = columnName.replace("_", " ");
        String[] words = formatted.split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.length() > 0) {
                result.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) {
                    result.append(word.substring(1));
                }
                result.append(" ");
            }
        }
        return result.toString().trim();
    }

    /**
     * 캐시 초기화 (테스트용 또는 필요시)
     */
    public void clearCache() {
        tableDescriptionCache.clear();
        columnDescriptionCache.clear();
    }
}

