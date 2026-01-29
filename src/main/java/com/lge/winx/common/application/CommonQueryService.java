package com.lge.winx.common.application;

import com.lge.winx.common.api.dto.ComCodeItemDto;
import com.lge.winx.common.api.dto.ComGroupCodeItemDto;
import com.lge.winx.common.application.port.CommonQueryUseCase;
import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.entity.ComGroupCode;
import com.lge.winx.common.persistence.port.CommonQueryPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommonQueryService implements CommonQueryUseCase {

    private final CommonQueryPort commonQueryPort;

    @Override
    public List<ComCodeItemDto> getCodesByGroupCode(String groupCode) {
        return commonQueryPort.findActiveCodesByGroupCode(groupCode).stream()
                .map(this::toComCodeItemDto)
                .toList();
    }

    @Override
    public List<ComGroupCodeItemDto> getGroupCodes() {
        return commonQueryPort.findAllActiveGroupCodes().stream()
                .map(this::toComGroupCodeItemDto)
                .toList();
    }

    private ComCodeItemDto toComCodeItemDto(ComCode e) {
        return ComCodeItemDto.builder()
                .groupCode(e.getGroupCode())
                .code(e.getCode())
                .name(e.getName())
                .nameEn(e.getNameEn())
                .description(e.getDescription())
                .sortOrder(e.getSortOrder())
                .build();
    }

    private ComGroupCodeItemDto toComGroupCodeItemDto(ComGroupCode e) {
        return ComGroupCodeItemDto.builder()
                .groupCode(e.getGroupCode())
                .name(e.getName())
                .nameEn(e.getNameEn())
                .description(e.getDescription())
                .build();
    }
}
