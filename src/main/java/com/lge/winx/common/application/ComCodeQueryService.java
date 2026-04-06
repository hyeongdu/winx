package com.lge.winx.common.application;

import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.api.dto.ComGroupCodeResponse;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.entity.ComGroupCode;
import com.lge.winx.common.persistence.entity.CostCenter;
import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.enums.ComCodeGroup;
import com.lge.winx.common.persistence.port.ComCodeQueryPort;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ComCodeQueryService implements ComCodeQueryUseCase {

    private static final String LANG_EN = "en";

    private final ComCodeQueryPort comCodeQueryPort;

    @Override
    public List<ComCodeResponse> getCodesByGroupCode(String groupCode, String lang) {
        return comCodeQueryPort.findActiveCodesByGroupCode(groupCode).stream()
                .map(e -> toComCodeResponse(e, lang))
                .toList();
    }

    @Override
    public List<ComGroupCodeResponse> getGroupCodes(String lang) {
        return comCodeQueryPort.findAllActiveGroupCodes().stream()
                .map(e -> toComGroupCodeResponse(e, lang))
                .toList();
    }

    @Override
    public List<ComCodeResponse> getLegalEntity(String lang) {
        return comCodeQueryPort.findActiveLegalEntities().stream()
                .map(e -> toComCodeResponse(e.getCode(), e.getName(), e.getNameEn(), lang))
                .toList();
    }

    @Override
    public List<ComCodeResponse> getCostCenter(String lang) {
        return comCodeQueryPort.findActiveCostCenters().stream()
                .map(e -> toComCodeResponse(e.getCode(), e.getName(), e.getNameEn(), lang))
                .toList();
    }

    @Override
    public List<ComCodeResponse> getDepartment(String lang) {
        return comCodeQueryPort.findActiveDepartments().stream()
                .map(e -> toComCodeResponse(e.getCode(), e.getName(), e.getNameEn(), lang))
                .toList();
    }

    @Override
    public List<ComCodeResponse> getPositions(String lang) {
        return comCodeQueryPort.findActivePositions().stream()
                .map(e -> toComCodeResponse(e.getCode(), e.getName(), e.getNameEn(), lang))
                .toList();
    }

    @Override
    public ComCodeResponse getLegalEntityByCode(String code, String lang) {
        if (code == null || code.isBlank()) {
            return null;
        }
        return comCodeQueryPort.findLegalEntitiesByCodes(List.of(code)).stream()
                .findFirst()
                .map(e -> toComCodeResponse(e.getCode(), e.getName(), e.getNameEn(), lang))
                .orElse(null);
    }

    @Override
    public ComCodeResponse getCostCenterByCode(String code, String lang) {
        if (code == null || code.isBlank()) {
            return null;
        }
        return comCodeQueryPort.findCostCentersByCodes(List.of(code)).stream()
                .findFirst()
                .map(e -> toComCodeResponse(e.getCode(), e.getName(), e.getNameEn(), lang))
                .orElse(null);
    }

    @Override
    public ComCodeResponse getDepartmentByCode(String code, String lang) {
        if (code == null || code.isBlank()) {
            return null;
        }
        return comCodeQueryPort.findDepartmentByCode(code)
                .map(e -> toComCodeResponse(e.getCode(), e.getName(), e.getNameEn(), lang))
                .orElse(null);
    }

    @Override
    public Optional<String> getCodeByGroupCodeAndNameEn(String groupCode, String nameEn) {
        return comCodeQueryPort.findCodeByGroupCodeAndNameEn(groupCode, nameEn)
                .map(ComCode::getCode);
    }

    @Override
    public Optional<String> getLegalEntityCodeByNameEn(String nameEn) {
        return comCodeQueryPort.findLegalEntityByNameEn(nameEn)
                .map(LegalEntity::getCode);
    }

    @Override
    public Optional<String> getCostCenterCodeByNameEn(String nameEn) {
        return comCodeQueryPort.findCostCenterByNameEn(nameEn)
                .map(CostCenter::getCode);
    }

    @Override
    public Map<String, String> getLegalEntityNameEnToCodeMap() {
        Map<String, String> map = new LinkedHashMap<>();
        for (LegalEntity e : comCodeQueryPort.findActiveLegalEntities()) {
            if (e.getNameEn() != null && !e.getNameEn().isBlank()) {
                map.put(e.getNameEn().trim().toLowerCase(), e.getCode());
            }
        }
        return map;
    }

    @Override
    public Map<String, String> getCostCenterNameEnToCodeMap() {
        Map<String, String> map = new LinkedHashMap<>();
        for (CostCenter e : comCodeQueryPort.findActiveCostCenters()) {
            if (e.getNameEn() != null && !e.getNameEn().isBlank()) {
                map.put(e.getNameEn().trim().toLowerCase(), e.getCode());
            }
        }
        return map;
    }

    @Override
    public List<String> findDepartmentCodesByNameContaining(String keyword) {
        return comCodeQueryPort.findDepartmentCodesByNameContaining(keyword);
    }

    @Override
    public Map<String, String> getTaskStatusNameEnToCodeMap() {
        Map<String, String> map = new LinkedHashMap<>();
        for (ComCode e : comCodeQueryPort.findActiveCodesByGroupCode(ComCodeGroup.TASK_STATUS_CODE.getGroupCode())) {
            if (e.getNameEn() != null && !e.getNameEn().isBlank()) {
                map.put(e.getNameEn().trim().toLowerCase(), e.getCode());
            }
        }
        return map;
    }

    private boolean isEnglish(String lang) {
        return lang != null && lang.toLowerCase().startsWith(LANG_EN);
    }

    private String resolveName(String name, String nameEn, String lang) {
        if (isEnglish(lang) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return name != null ? name : "";
    }

    private ComCodeResponse toComCodeResponse(ComCode e, String lang) {
        return ComCodeResponse.builder()
                .code(e.getCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .build();
    }

    private ComGroupCodeResponse toComGroupCodeResponse(ComGroupCode e, String lang) {
        return ComGroupCodeResponse.builder()
                .groupCode(e.getGroupCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .description(e.getDescription())
                .build();
    }

    private ComCodeResponse toComCodeResponse(String code, String name, String nameEn, String lang) {
        return ComCodeResponse.builder()
                .code(code)
                .name(resolveName(name, nameEn, lang))
                .build();
    }
}
