package com.lge.winx.mail.dto;

import com.lge.winx.common.enums.ComApprovalTypeCode;
import lombok.Builder;
import lombok.Getter;

/**
 * 승인 대기 문서 메일 DTO (유동 데이터만)
 *
 * <p>
 * {@link com.lge.winx.mail.enums.MailTemplate#APPROVAL} 템플릿에 전달하는 데이터.
 * 호출 시 아래 필드만 채우면 됩니다.
 * </p>
 *
 * <h3>호출 예시</h3>
 * <pre>
 * ApprovalMailDto.builder()
 *     .approverName("김결재")
 *     .requesterName("홍길동")
 *     .requestType(ComApprovalTypeCode.AUTHORITY_TRANSFER)  // 권한 이관, 레벨 상향 등
 *     .measureTitle("2026 원가절감 과제")
 *     .requestDate("2026-02-26 10:42")
 *     .build();
 * </pre>
 */
@Getter
@Builder
public class ApprovalMailDto {

    /** 결재자 이름 (수신자). 메일 인사말 "안녕하세요, OOO님"에 사용 */
    private String approverName;
    /** 결재를 요청한 사람 이름 */
    private String requesterName;
    /** 요청 유형 (템플릿에서 {@link ComApprovalTypeCode#getName()} 표시) */
    private ComApprovalTypeCode requestType;
    /** 결재 대상 과제명 */
    private String measureTitle;
    /** 결재 요청 일시 (표시용 문자열, 예: "2026-02-26 10:42") */
    private String requestDate;
    /** 결재 페이지 이동 링크 URL (email-redirect 경유) */
    private String myApprovalsLink;
}
