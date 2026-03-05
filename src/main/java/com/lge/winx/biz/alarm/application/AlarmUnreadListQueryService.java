package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmHeaderItem;
import com.lge.winx.biz.alarm.application.port.AlarmUnreadListQueryUseCase;
import com.lge.winx.biz.alarm.persistence.entity.Alarm;
import com.lge.winx.biz.alarm.persistence.repository.AlarmJpaRepository;
import com.lge.winx.common.enums.ComAlarmActionCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AlarmUnreadListQueryService implements AlarmUnreadListQueryUseCase {

    private static final String LANG_EN = "en";

    private final AlarmJpaRepository alarmJpaRepository;

    @Override
    public Page<AlarmHeaderItem> getMyUnread(Long businessId, Pageable pageable, String lang) {
        String receiverId = resolveCurrentUserId();
        Page<Alarm> page = alarmJpaRepository.findByReceiverIdAndNodeBusinessIdAndIsReadFalseOrderByRegDtmDesc(
                receiverId, businessId, pageable);
        return page.map(alarm -> toHeaderItem(alarm, lang));
    }

    private String resolveCurrentUserId() {
        try {
            String userId = ContextInfoUtil.getContextMemberNoToString();
            if (userId == null || userId.isBlank()) {
                throw new CustomApiException(BaseErrorCode.UNAUTHORIZED, "인증 정보가 없습니다.");
            }
            return userId;
        } catch (RuntimeException e) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED, "인증 정보가 없습니다.");
        }
    }

    private AlarmHeaderItem toHeaderItem(Alarm alarm, String lang) {
        ComAlarmActionCode actionCode = ComAlarmActionCode.fromCode(alarm.getAlarmActionCode());
        boolean useEn = isEnglish(lang);
        String title = resolveText(alarm.getTitle(), alarm.getTitleEn(), useEn);
        String message = resolveText(alarm.getMessage(), alarm.getMessageEn(), useEn);
        return AlarmHeaderItem.builder()
                .id(alarm.getId())
                .businessId(alarm.getNodeBusinessId())
                .measureId(alarm.getNodeMeasureId())
                .alarmActionCode(actionCode)
                .title(title)
                .message(message)
                .regDtm(alarm.getRegDtm())
                .build();
    }

    private boolean isEnglish(String lang) {
        return lang != null && lang.toLowerCase().startsWith(LANG_EN);
    }

    private String resolveText(String ko, String en, boolean useEn) {
        if (useEn && en != null && !en.isBlank()) {
            return en;
        }
        return ko != null ? ko : "";
    }
}
