package com.lge.winx.common.mail;

import lombok.Builder;
import lombok.Getter;

/**
 * 결재 요청 메일 DTO
 *
 * <p>
 * {@code mail/approval-request} 템플릿에 전달하는 변수를 타입 안전하게 정의합니다.
 * 모든 필드는 {@code @Builder.Default} 로 기본값을 가지므로 필요한 필드만 설정하면 됩니다.
 * </p>
 *
 * <h3>사용 예시</h3>
 *
 * <pre>
 * ApprovalRequestMailDto dto = ApprovalRequestMailDto.builder()
 *         .approverName("김결재")
 *         .requesterName("홍길동")
 *         .measureTitle("2026 원가절감 과제")
 *         .requestDate("2026-02-26 10:42")
 *         .approvalUrl("https://winx.lge.com/approval/1")
 *         .build();
 *
 * mailService.sendTemplateMail(to, "[WinX] 결재 요청", ApprovalRequestMailDto.TEMPLATE, dto);
 * </pre>
 */
@Getter
@Builder
public class ApprovalRequestMailDto {

    /** 템플릿 이름 */
    public static final String TEMPLATE = "mail/approval-request";

    // ── 헤더 ─────────────────────────────────────
    /** 헤더 타이틀 (기본: "✅ 결재 요청이 도착했습니다") */
    @Builder.Default
    private String headerTitle = "✅ 결재 요청이 도착했습니다";

    /** 헤더 서브타이틀 (기본: "아래 내용을 확인하고 결재를 진행해 주세요.") */
    @Builder.Default
    private String headerSubtitle = "아래 내용을 확인하고 결재를 진행해 주세요.";

    // ── 인사말 영역 ──────────────────────────────
    /** 결재자 이름 */
    private String approverName;

    /** 요청자 이름 */
    private String requesterName;

    // ── 과제 정보 테이블 ─────────────────────────
    /** 섹션 라벨 (기본: "과제 정보") */
    @Builder.Default
    private String sectionLabel = "과제 정보";

    /** "과제명" 컬럼 라벨 (기본: "과제명") */
    @Builder.Default
    private String labelMeasureTitle = "과제명";

    /** "요청자" 컬럼 라벨 (기본: "요청자") */
    @Builder.Default
    private String labelRequesterName = "요청자";

    /** "요청일시" 컬럼 라벨 (기본: "요청일시") */
    @Builder.Default
    private String labelRequestDate = "요청일시";

    /** 과제명 값 */
    private String measureTitle;

    /** 요청일시 값 (예: "2026-02-26 10:42") */
    private String requestDate;

    // ── 안내 박스 ────────────────────────────────
    /** 안내 박스 문구 (기본: 신속 결재 요청 안내) */
    @Builder.Default
    private String infoText = "ℹ️\u00a0신속한 결재 처리를 부탁드립니다. 결재가 지연될 경우 업무 진행에 영향이 있을 수 있습니다.";

    // ── CTA 버튼 ─────────────────────────────────
    /** 결재 화면 링크 URL (null 이면 버튼 미노출) */
    private String approvalUrl;

    /** CTA 버튼 라벨 (기본: "지금 결재하기 →") */
    @Builder.Default
    private String actionLabel = "지금 결재하기 →";

    /** 버튼 아래 힌트 문구 (기본: "버튼 클릭 시 WinX 결재 화면으로 이동합니다") */
    @Builder.Default
    private String actionHint = "버튼 클릭 시 WinX 결재 화면으로 이동합니다";

    // ── 푸터 ─────────────────────────────────────
    /** 푸터 브랜드명 (기본: "LG WinX") */
    @Builder.Default
    private String footerBrand = "LG WinX";

    /** 푸터 안내 문구 (기본: 자동 발송 안내) */
    @Builder.Default
    private String footerNote = "본 메일은 LG WinX 시스템에서 자동 발송된 메일입니다.<br/>문의사항은 시스템 관리자에게 연락해 주세요.";

    /** 푸터 저작권 문구 (기본: "© 2026 LG Electronics. All rights reserved.") */
    @Builder.Default
    private String footerCopyright = "© 2026 LG Electronics. All rights reserved.";
}
