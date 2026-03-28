package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.port.MeasureAccountBusinessUpdateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccountBusiness;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountCommandPort;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountBusinessCommandPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeasureAccountBusinessUpdateService implements MeasureAccountBusinessUpdateUseCase {

    private final MeasureAccountBusinessCommandPort measureAccountBusinessCommandPort;
    private final MeasureAccountCommandPort measureAccountCommandPort;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;

    @Override
    @Transactional
    public void updateMeasureAccountBusiness(String code, Long nodeBusinessId, Boolean isActive) {
        // 마스터 테이블에 코드가 존재하는지 확인
        MeasureAccount target = lookUpCodeQueryPort.findMeasureAccountByCode(code)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.LOOKUP_NOT_FOUND));

        List<String> targetCodes = new ArrayList<>();
        targetCodes.add(code);

        // 대계정(level=1)을 토글하면 하위 중계정(level=2)에도 동일 상태를 전파한다.
        if (Integer.valueOf(1).equals(target.getLevel())) {
            List<String> childCodes = measureAccountCommandPort.findChildrenByParentCodeOrderBySortOrderAsc(code).stream()
                    .map(MeasureAccount::getCode)
                    .toList();
            targetCodes.addAll(childCodes);
        }

        for (String targetCode : targetCodes) {
            upsertBusinessActive(targetCode, nodeBusinessId, isActive);
        }
    }

    private void upsertBusinessActive(String code, Long nodeBusinessId, Boolean isActive) {
        MeasureAccountBusiness business = measureAccountBusinessCommandPort
                .findByMeasureAccountCodeAndNodeBusinessId(code, nodeBusinessId)
                .orElse(new MeasureAccountBusiness());

        if (business.getId() == null) {
            business.setMeasureAccountCode(code);
            business.setNodeBusinessId(nodeBusinessId);
            business.setRegId(ContextInfoUtil.getContextMemberNoToString());
            business.setRegDtm(AppClock.nowDateTime());
        } else {
            business.setUpdId(ContextInfoUtil.getContextMemberNoToString());
            business.setUpdDtm(AppClock.nowDateTime());
        }

        business.setIsActive(isActive);
        measureAccountBusinessCommandPort.save(business);
    }
}
