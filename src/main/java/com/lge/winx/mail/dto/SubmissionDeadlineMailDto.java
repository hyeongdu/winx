package com.lge.winx.mail.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 월별 마감기간 도래 알림 메일 DTO
 *
 * <p>
 * 호출부는 <strong>year, month, daysLeft</strong>만 넘기면 됩니다.
 * 인사말·제목·본문 문구는 템플릿에서 조합합니다.
 * </p>
 *
 * <h3>호출 예시</h3>
 * <pre>
 * SubmissionDeadlineMailDto.builder()
 *     .recipientName("홍길동")
 *     .year(2026)
 *     .month(6)
 *     .daysLeft(5)
 *     .build();
 * </pre>
 */
@Getter
@Builder
public class SubmissionDeadlineMailDto {

    /** 수신자 이름 ("안녕하세요, OOO님") */
    private String recipientName;
    /** 마감 연도 (예: 2026) */
    private int year;
    /** 마감 월 (1~12) */
    private int month;
    /** 마감일까지 남은 일수 (예: 5 → "마감일이 5일 남았습니다") */
    private int daysLeft;
}
