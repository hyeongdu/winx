package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUserQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityReaderUserResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityReadersResponse;
import com.lge.winx.biz.measure.nodemeasure.api.mapper.MeasureSecurityStaffingUserMapper;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityReadersQueryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSecurityUser;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSecurityUserRepository;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureSecurityReadersQueryService implements MeasureSecurityReadersQueryUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureSecurityUserRepository measureSecurityUserRepository;
    private final NodeStaffingUserQueryPort nodeStaffingUserQueryPort;

    @Override
    public MeasureSecurityReadersResponse getReaders(Long businessId, Long measureId, String lang) {
        requireMeasureInBusiness(businessId, measureId);
        List<MeasureSecurityUser> links = measureSecurityUserRepository.findByNodeMeasureIdOrderByIdAsc(measureId);
        if (links.isEmpty()) {
            return new MeasureSecurityReadersResponse(List.of());
        }
        List<Long> readerIds = links.stream().map(MeasureSecurityUser::getReaderId).toList();
        List<UserStaffingDto> users =
                nodeStaffingUserQueryPort.findUsersByBusinessIdAndUserIds(businessId, readerIds, lang);
        Map<Long, UserStaffingDto> byUserId = users.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(UserStaffingDto::getUserId, u -> u, (a, b) -> a, LinkedHashMap::new));

        List<MeasureSecurityReaderUserResponse> ordered = new ArrayList<>();
        for (Long readerId : readerIds) {
            UserStaffingDto dto = byUserId.get(readerId);
            if (dto == null) {
                log.warn("MeasureSecurity readers: user not resolved | measureId={} readerId={}", measureId, readerId);
                continue;
            }
            MeasureSecurityReaderUserResponse row = MeasureSecurityStaffingUserMapper.toReaderRow(dto);
            if (row != null) {
                ordered.add(row);
            }
        }
        return new MeasureSecurityReadersResponse(ordered);
    }

    private void requireMeasureInBusiness(Long businessId, Long measureId) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND));
        if (!businessId.equals(measure.getNodeBusinessId())) {
            throw new CustomApiException(
                    BaseErrorCode.INVALID_REQUEST,
                    "Measure does not belong to the business: measureId=" + measureId + ", businessId=" + businessId);
        }
    }
}
