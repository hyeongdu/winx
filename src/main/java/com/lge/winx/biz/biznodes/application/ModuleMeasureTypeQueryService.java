package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.api.dto.ModuleMeasureTypeItemResponse;
import com.lge.winx.biz.biznodes.api.dto.ModuleMeasureTypesResponse;
import com.lge.winx.biz.biznodes.application.port.ModuleMeasureTypeQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.entity.ModuleMeasureType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.repository.ModuleMeasureTypeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.entity.MeasureTypeBusiness;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeBusinessJpaRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ModuleMeasureTypeQueryService implements ModuleMeasureTypeQueryUseCase {

    private final NodeModuleRepository nodeModuleRepository;
    private final ModuleMeasureTypeRepository moduleMeasureTypeRepository;
    private final MeasureTypeJpaRepository measureTypeJpaRepository;
    private final MeasureTypeBusinessJpaRepository measureTypeBusinessJpaRepository;

    @Override
    @Nullable
    public ModuleMeasureTypesResponse getModuleMeasureTypes(Long moduleId, String lang) {
        Optional<NodeModule> module = nodeModuleRepository.findById(moduleId);
        if (module.isEmpty()) {
            return null;
        }
        Long nodeBusinessId = module.get().getNodeBusinessId();
        List<String> codes = moduleMeasureTypeRepository.findByNodeModuleId(moduleId).stream()
                .map(ModuleMeasureType::getMeasureTypeCode)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (codes.isEmpty()) {
            return new ModuleMeasureTypesResponse(moduleId, List.of());
        }
        Map<String, MeasureType> typeByCode = measureTypeJpaRepository.findAllById(codes).stream()
                .collect(Collectors.toMap(MeasureType::getCode, Function.identity(), (a, b) -> a));
        Map<String, Boolean> businessActiveByCode = measureTypeBusinessJpaRepository.findByNodeBusinessId(nodeBusinessId).stream()
                .collect(Collectors.toMap(MeasureTypeBusiness::getMeasureTypeCode, MeasureTypeBusiness::getIsActive, (a, b) -> a));
        String normalizedLang = lang == null || lang.isBlank() ? "ko" : lang.trim();
        List<ModuleMeasureTypeItemResponse> items = codes.stream()
                .sorted(Comparator
                        .comparing((String code) -> sortOrder(typeByCode.get(code)))
                        .thenComparing(code -> code))
                .map(code -> new ModuleMeasureTypeItemResponse(
                        code,
                        resolveDisplayName(code, typeByCode.get(code), normalizedLang),
                        resolveIsActive(typeByCode.get(code), businessActiveByCode.get(code))))
                .toList();
        return new ModuleMeasureTypesResponse(moduleId, items);
    }

    private static int sortOrder(MeasureType mt) {
        if (mt == null || mt.getSortOrder() == null) {
            return Integer.MAX_VALUE;
        }
        return mt.getSortOrder();
    }

    private static String resolveDisplayName(String code, MeasureType mt, String lang) {
        if (mt == null) {
            return code != null ? code : "";
        }
        if ("en".equalsIgnoreCase(lang)) {
            if (mt.getNameEn() != null && !mt.getNameEn().isBlank()) {
                return mt.getNameEn();
            }
            return mt.getName() != null ? mt.getName() : "";
        }
        return mt.getName() != null ? mt.getName() : "";
    }

    private static Boolean resolveIsActive(MeasureType mt, Boolean businessIsActive) {
        if (businessIsActive != null) {
            return businessIsActive;
        }
        return mt != null ? mt.getIsActive() : Boolean.FALSE;
    }
}
