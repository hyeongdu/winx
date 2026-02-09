package com.lge.winx.common.application;

import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.api.dto.ComGroupCodeResponse;
import com.lge.winx.common.api.dto.CurrencyResponse;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.entity.ComGroupCode;
import com.lge.winx.common.persistence.entity.Currency;
import com.lge.winx.common.persistence.port.ComCodeQueryPort;
import java.util.List;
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
    public List<CurrencyResponse> getCurrencyList(String lang) {
        return comCodeQueryPort.findActiveCurrencies().stream()
                .map(e -> toCurrencyResponse(e, lang))
                .toList();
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

    private CurrencyResponse toCurrencyResponse(Currency e, String lang) {
        return CurrencyResponse.builder()
                .code(e.getCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .description(e.getDescription())
                .sortOrder(e.getSortOrder())
                .build();
    }
}
