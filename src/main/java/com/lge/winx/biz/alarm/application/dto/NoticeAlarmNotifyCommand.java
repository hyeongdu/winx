package com.lge.winx.biz.alarm.application.dto;

import com.lge.winx.account.user.enums.Role;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * 공지사항 알림 전송 명령.
 * 대상 사업 ID + 공지대상(역할) 목록으로 수신자 조회 후 알림 전송.
 */
@Getter
@Builder
public class NoticeAlarmNotifyCommand {

    /** 대상 사업 ID (공지사항이 속한 사업) */
    private final Long nodeBusinessId;
    /** 공지대상(알림 수신자) 역할 코드 목록 (복수선택) - 기존 {@link Role} enum 사용 */
    private final List<Role> recipientRoleCodes;
    /** 공지 제목 */
    private final String noticeTitle;
    /** 작성일시 (메시지에 표시) */
    private final LocalDateTime writtenAt;
}
