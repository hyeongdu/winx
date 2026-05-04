package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.api.dto.NodeStaffingResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityDetailResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityReaderUserResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityDetailQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityReadersQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityStaffingQueryUseCase;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureSecurityDetailQueryService implements MeasureSecurityDetailQueryUseCase {

    private final MeasureSecurityStaffingQueryUseCase measureSecurityStaffingQueryUseCase;
    private final MeasureSecurityReadersQueryUseCase measureSecurityReadersQueryUseCase;

    @Override
    public MeasureSecurityDetailResponse getDetail(Long businessId, Long measureId, String lang) {
        NodeStaffingResponse staffing =
                measureSecurityStaffingQueryUseCase.getStaffing(businessId, measureId, lang).getStaffing();
        List<MeasureSecurityReaderUserResponse> readers =
                measureSecurityReadersQueryUseCase.getReaders(businessId, measureId, lang).getReaders();
        return new MeasureSecurityDetailResponse(staffing, readers);
    }
}
