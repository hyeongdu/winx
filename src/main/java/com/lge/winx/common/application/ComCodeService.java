package com.lge.winx.common.application;

import com.lge.winx.common.api.dto.ComCodeDto;
import com.lge.winx.common.api.dto.ComGroupCodeDto;
import com.lge.winx.common.application.port.ComCodeUseCase;
import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.entity.ComGroupCode;
import com.lge.winx.common.persistence.port.CommonCodePort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ComCodeService implements ComCodeUseCase {

    private static final String LANG_EN = "en";

    private final CommonCodePort commonCodePort;

    @Override
    public List<ComCodeDto> getCodesByGroupCode(String groupCode, String lang) {
        return commonCodePort.findActiveCodesByGroupCode(groupCode).stream()
                .map(e -> toComCodeDto(e, lang))
                .toList();
    }

    @Override
    public List<ComGroupCodeDto> getGroupCodes(String lang) {
        return commonCodePort.findAllActiveGroupCodes().stream()
                .map(e -> toComGroupCodeDto(e, lang))
                .toList();
    }

    @Override
    public List<ComCodeDto> getLegalEntity(String lang) {
        return commonCodePort.findActiveLegalEntities().stream()
                .map(e -> toComCodeDto(e.getCode(), e.getName(), e.getNameEn(), lang))
                .toList();
    }

    @Override
    public List<ComCodeDto> getCostCenter(String lang) {
        return commonCodePort.findActiveCostCenters().stream()
                .map(e -> toComCodeDto(e.getCode(), e.getName(), e.getNameEn(), lang))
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

    private ComCodeDto toComCodeDto(ComCode e, String lang) {
        return ComCodeDto.builder()
                .code(e.getCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .build();
    }

    private ComGroupCodeDto toComGroupCodeDto(ComGroupCode e, String lang) {
        return ComGroupCodeDto.builder()
                .groupCode(e.getGroupCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .description(e.getDescription())
                .build();
    }

    private ComCodeDto toComCodeDto(String code, String name, String nameEn, String lang) {
        return ComCodeDto.builder()
                .code(code)
                .name(resolveName(name, nameEn, lang))
                .build();
    }
}
