package com.lge.winx.mail.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 월별 마감 미제출 알림 메일 DTO
 *
 * <p>
 * 호출부는 <strong>year, month, measureTitle</strong>만 넘기면 됩니다.
 * 인사말·제목·본문 문구는 템플릿에서 조합합니다.
 * </p>
 *
 * <h3>호출 예시</h3>
 * <pre>
 * SubmissionUnsubmittedMailDto.builder()
 *     .recipientName("홍길동")
 *     .year(2026)
 *     .month(3)
 *     .measureTitle("2026 원가절감 과제")
 *     .build();
 * </pre>
 */
@Getter
@Builder
public class SubmissionUnsubmittedMailDto {

    /** 수신자 이름 ("안녕하세요, OOO님") */
    private String recipientName;
    /** 마감 연도 (예: 2026) */
    private int year;
    /** 마감 월 (1~12) */
    private int month;
    /** 미제출 과제명 (본문에 표시) */
    private String measureTitle;
}
