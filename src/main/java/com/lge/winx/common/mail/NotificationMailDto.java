package com.lge.winx.common.mail;

import lombok.Builder;
import lombok.Getter;

/**
 * 일반 알림 메일 DTO
 *
 * <p>
 * {@code mail/notification} 템플릿에 전달하는 변수를 타입 안전하게 정의합니다.
 * 모든 필드는 {@code @Builder.Default} 로 기본값을 가지므로 필요한 필드만 설정하면 됩니다.
 * </p>
 *
 * <h3>사용 예시</h3>
 *
 * <pre>
 * NotificationMailDto dto = NotificationMailDto.builder()
 *         .recipientName("홍길동")
 *         .title("알림 제목")
 *         .message("알림 내용")
 *         .actionUrl("https://winx.lge.com/...") // 없으면 버튼 미노출
 *         .build();
 *
 * mailService.sendTemplateMail(to, "[WinX] 알림", NotificationMailDto.TEMPLATE, dto);
 * </pre>
 */
@Getter
@Builder
public class NotificationMailDto {

    /** 템플릿 이름 */
    public static final String TEMPLATE = "mail/notification";

    // ── 인사말 영역 ──────────────────────────────
    /** 수신자 이름 */
    private String recipientName;

    /** 인사말 본문 (기본: "WinX 시스템에서 알림이 도착했습니다.") */
    @Builder.Default
    private String bodyIntro = "WinX 시스템에서 알림이 도착했습니다.";

    // ── 알림 박스 ────────────────────────────────
    /** 알림 박스 제목 */
    private String title;

    /** 알림 박스 본문 */
    private String message;

    // ── CTA 버튼 ─────────────────────────────────
    /** CTA 버튼 링크 URL (null 이면 버튼 미노출) */
    private String actionUrl;

    /** CTA 버튼 라벨 (기본: "WinX 바로가기") */
    @Builder.Default
    private String actionLabel = "WinX 바로가기";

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
