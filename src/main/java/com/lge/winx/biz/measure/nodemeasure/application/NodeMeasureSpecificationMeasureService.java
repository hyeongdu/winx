package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationMeasureResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.UserRefResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationMeasureUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NodeMeasureSpecificationMeasureService implements NodeMeasureSpecificationMeasureUseCase {

    private final NodeMeasureRepository nodeMeasureRepository;
    private final UserQueryPort userQueryPort;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Override
    public SpecificationMeasureResponse getSpecificationMeasure(Long id, String lang) {
        NodeMeasure measure = nodeMeasureRepository.findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + id));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                measure.getNodeBusinessId(), measure.getId());

        var userIds = Stream.of(measure.getModuleLeaderId(), measure.getModuleControllerId())
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> userNameMap = userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));

        SpecificationMeasureResponse response = new SpecificationMeasureResponse();
        response.setId(measure.getId());
        response.setTrackingId(measure.getTrackingId());
        response.setModuleLeader(toUserRef(measure.getModuleLeaderId(), userNameMap));
        response.setMeasureFrequency(toMeasureFrequency(measure.getMeasureFrequencyCode(), lang));
        response.setMeasureCustomized(toMeasureCustomized(measure.getMeasureCustomizedCode(), lang));
        response.setDescription(measure.getDescription());
        response.setModuleController(toUserRef(measure.getModuleControllerId(), userNameMap));
        response.setMeasureAccount(toMeasureAccount(measure.getMeasureAccountCode(), lang));
        response.setAssumptionOfMeasure(measure.getAssumptionOfMeasure());
        response.setCurrency(measure.getCurrencyCode());
        return response;
    }

    private UserRefResponse toUserRef(Long userId, Map<Long, String> userNameMap) {
        if (userId == null) {
            return null;
        }
        UserRefResponse ref = new UserRefResponse();
        ref.setId(userId);
        ref.setName(userNameMap.get(userId));
        return ref;
    }

    private ComCodeResponse toMeasureFrequency(String code, String lang) {
        if (code == null || code.isBlank()) {
            return null;
        }
        Optional<MeasureFrequency> optional = lookUpCodeQueryPort.findMeasureFrequencyByCode(code);
        if (optional == null || optional.isEmpty()) {
            return ComCodeResponse.builder().code(code).name(null).build();
        }
        MeasureFrequency entity = optional.get();
        return ComCodeResponse.builder()
                .code(entity.getCode())
                .name(resolveName(entity.getName(), entity.getNameEn(), lang))
                .build();
    }

    private ComCodeResponse toMeasureCustomized(String code, String lang) {
        if (code == null || code.isBlank()) {
            return null;
        }
        Optional<MeasureCustomized> optional = lookUpCodeQueryPort.findMeasureCustomizedByCode(code);
        if (optional == null || optional.isEmpty()) {
            return ComCodeResponse.builder().code(code).name(null).build();
        }
        MeasureCustomized entity = optional.get();
        return ComCodeResponse.builder()
                .code(entity.getCode())
                .name(entity.getName())
                .build();
    }

    private ComCodeResponse toMeasureAccount(String code, String lang) {
        if (code == null || code.isBlank()) {
            return null;
        }
        Optional<MeasureAccount> optional = lookUpCodeQueryPort.findMeasureAccountByCode(code);
        if (optional == null || optional.isEmpty()) {
            return ComCodeResponse.builder().code(code).name(null).build();
        }
        MeasureAccount entity = optional.get();
        return ComCodeResponse.builder()
                .code(entity.getCode())
                .name(resolveName(entity.getName(), entity.getNameEn(), lang))
                .build();
    }

    private String resolveName(String name, String nameEn, String lang) {
        if ("en".equalsIgnoreCase(lang) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return name;
    }
}
