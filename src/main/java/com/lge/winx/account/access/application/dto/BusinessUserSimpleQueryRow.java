package com.lge.winx.account.access.application.dto;

/**
 * 사업별 사용자 간단 목록용 쿼리 행. 직위명은 애플리케이션에서 {@code positionCode}로 조합한다.
 */
public record BusinessUserSimpleQueryRow(Long id, String name, String positionCode) {
}
