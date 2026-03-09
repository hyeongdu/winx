package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanUpdateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialPlanUpdateUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PotentialPlanUpdateService implements PotentialPlanUpdateUseCase {

    @Override
    public void updatePotentialPlan(PotentialPlanUpdateCommand command) {
        // TODO: 나중에 구현. measureId·from/to 통화·수정·추가 건 Map 한 번에 처리.
        if (command != null && command.getChanges() != null && !command.getChanges().isEmpty()) {
            log.info("updatePotentialPlan: measureId={}, fromCurrency={}, toCurrency={}, changeCount={}",
                    command.getMeasureId(), command.getFromCurrencyCode(), command.getToCurrencyCode(),
                    command.getChanges().size());
        }
    }
}
