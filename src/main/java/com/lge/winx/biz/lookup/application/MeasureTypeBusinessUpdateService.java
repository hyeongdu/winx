package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.port.MeasureTypeBusinessUpdateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureTypeBusiness;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.lookup.persistence.port.MeasureTypeBusinessCommandPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeasureTypeBusinessUpdateService implements MeasureTypeBusinessUpdateUseCase {

    private final MeasureTypeBusinessCommandPort measureTypeBusinessCommandPort;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;

    @Override
    @Transactional
    public void updateMeasureTypeBusiness(String code, Long nodeBusinessId, Boolean isActive) {
        // 마스터 테이블에 코드가 존재하는지 확인
        lookUpCodeQueryPort.findMeasureTypeByCode(code)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.LOOKUP_NOT_FOUND));

        // 비즈니스 테이블에서 조회 (있으면 update, 없으면 insert)
        MeasureTypeBusiness business = measureTypeBusinessCommandPort
                .findByMeasureTypeCodeAndNodeBusinessId(code, nodeBusinessId)
                .orElse(new MeasureTypeBusiness());

        if (business.getId() == null) {
            // 신규 생성
            business.setMeasureTypeCode(code);
            business.setNodeBusinessId(nodeBusinessId);
            business.setRegId(ContextInfoUtil.getContextMemberNoToString());
            business.setRegDtm(AppClock.nowDateTime());
        } else {
            // 기존 수정
            business.setUpdId(ContextInfoUtil.getContextMemberNoToString());
            business.setUpdDtm(AppClock.nowDateTime());
        }

        business.setIsActive(isActive);
        measureTypeBusinessCommandPort.save(business);
    }
}
