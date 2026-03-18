package com.lge.winx.mail.application.port;

import com.lge.winx.mail.enums.MailTemplate;

import java.util.List;

/**
 * 템플릿 메일 발송 UseCase (application port, SMTP)
 *
 * <p>
 * 다른 도메인 서비스에서는 이 포트를 주입받아 메일 발송을 요청하세요.
 * 템플릿 내부에서는 무조건 {@code data.xxx} 로 데이터를 참조합니다.
 * </p>
 */
public interface SendTemplateMailUseCase {

    /**
     * 템플릿 기반 메일 발송 (제목·템플릿 경로는 {@link MailTemplate}에서 결정)
     *
     * @param to       수신자 이메일
     * @param template 메일 템플릿
     * @param data     템플릿에 전달할 데이터 (템플릿에서 {@code data.xxx} 로 참조)
     */
    boolean send(String to, MailTemplate template, Object data);

    /**
     * 템플릿 기반 메일 발송 — 제목 직접 지정 (null이면 템플릿 기본 제목 사용)
     *
     * @param to       수신자 이메일
     * @param subject  제목 (null 가능)
     * @param template 메일 템플릿
     * @param data     템플릿에 전달할 데이터
     */
    boolean send(String to, String subject, MailTemplate template, Object data);

    /**
     * 수신자 userId로 템플릿 메일 발송 (userId → 이메일 조회 후 발송)
     *
     * @param userId   수신자 사용자 ID
     * @param template 메일 템플릿
     * @param data     템플릿에 전달할 데이터
     */
    boolean send(Long userId, MailTemplate template, Object data);

    /**
     * 템플릿 기반 메일 발송 — 수신자·참조 목록 (제목은 템플릿 기본값 사용).
     * <p>ccList null = 참조 없음.</p>
     *
     * @param toList   수신자 이메일 목록
     * @param ccList   참조(CC) 이메일 목록 (null 가능)
     * @param template 메일 템플릿
     * @param data     템플릿에 전달할 데이터
     */
    boolean send(List<String> toList, List<String> ccList, MailTemplate template, Object data);

    /**
     * 템플릿 기반 메일 발송 — 수신자·참조 목록, 제목 지정.
     * <p>ccList null = 참조 없음, subject null = 템플릿 기본 제목 사용.</p>
     *
     * @param toList   수신자 이메일 목록
     * @param ccList   참조(CC) 이메일 목록 (null 가능)
     * @param subject  제목 (null 가능)
     * @param template 메일 템플릿
     * @param data     템플릿에 전달할 데이터
     */
    boolean send(List<String> toList, List<String> ccList, String subject, MailTemplate template, Object data);

    /**
     * 템플릿 기반 메일 발송 — 수신자·참조 사용자 ID 목록 (제목은 템플릿 기본값 사용).
     * <p>ccUserIdList null = 참조 없음.</p>
     *
     * @param toUserIdList  수신자 사용자 ID 목록
     * @param ccUserIdList 참조(CC) 사용자 ID 목록 (null 가능)
     * @param template     메일 템플릿
     * @param data         템플릿에 전달할 데이터
     */
    boolean sendToUserIds(List<Long> toUserIdList, List<Long> ccUserIdList, MailTemplate template, Object data);

    /**
     * 템플릿 기반 메일 발송 — 수신자·참조 사용자 ID 목록, 제목 지정.
     * <p>ccUserIdList null = 참조 없음, subject null = 템플릿 기본 제목 사용.</p>
     *
     * @param toUserIdList  수신자 사용자 ID 목록
     * @param ccUserIdList 참조(CC) 사용자 ID 목록 (null 가능)
     * @param subject       제목 (null 가능)
     * @param template     메일 템플릿
     * @param data         템플릿에 전달할 데이터
     */
    boolean sendToUserIds(List<Long> toUserIdList, List<Long> ccUserIdList, String subject, MailTemplate template, Object data);
}
