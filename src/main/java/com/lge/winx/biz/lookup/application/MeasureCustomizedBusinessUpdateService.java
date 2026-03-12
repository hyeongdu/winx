package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.port.MeasureCustomizedBusinessUpdateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomizedBusiness;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.lookup.persistence.port.MeasureCustomizedBusinessCommandPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeasureCustomizedBusinessUpdateService implements MeasureCustomizedBusinessUpdateUseCase {

    private final MeasureCustomizedBusinessCommandPort measureCustomizedBusinessCommandPort;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;

    @Override
    @Transactional
    public void updateMeasureCustomizedBusiness(String code, Long nodeBusinessId, Boolean isActive) {
        // 마스터 테이블에 코드가 존재하는지 확인
        lookUpCodeQueryPort.findMeasureCustomizedByCode(code)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.LOOKUP_NOT_FOUND));

        // 비즈니스 테이블에서 조회 (있으면 update, 없으면 insert)
        MeasureCustomizedBusiness business = measureCustomizedBusinessCommandPort
                .findByMeasureCustomizedCodeAndNodeBusinessId(code, nodeBusinessId)
                .orElse(new MeasureCustomizedBusiness());

        if (business.getId() == null) {
            // 신규 생성
            business.setMeasureCustomizedCode(code);
            business.setNodeBusinessId(nodeBusinessId);
            business.setRegId(ContextInfoUtil.getContextMemberNoToString());
            business.setRegDtm(AppClock.nowDateTime());
        } else {
            // 기존 수정
            business.setUpdId(ContextInfoUtil.getContextMemberNoToString());
            business.setUpdDtm(AppClock.nowDateTime());
        }

        business.setIsActive(isActive);
        measureCustomizedBusinessCommandPort.save(business);
    }
}
