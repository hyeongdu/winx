package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccountBusiness;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomizedBusiness;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequencyBusiness;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.entity.MeasureTypeBusiness;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountBusinessJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureCustomizedBusinessJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureCustomizedJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureFrequencyBusinessJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureFrequencyJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeBusinessJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeJpaRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class LookUpCodeQueryAdapter implements LookUpCodeQueryPort {

    private final MeasureTypeJpaRepository measureTypeJpaRepository;
    private final MeasureTypeBusinessJpaRepository measureTypeBusinessJpaRepository;
    private final MeasureFrequencyJpaRepository measureFrequencyJpaRepository;
    private final MeasureFrequencyBusinessJpaRepository measureFrequencyBusinessJpaRepository;
    private final MeasureCustomizedJpaRepository measureCustomizedJpaRepository;
    private final MeasureCustomizedBusinessJpaRepository measureCustomizedBusinessJpaRepository;
    private final MeasureAccountJpaRepository measureAccountJpaRepository;
    private final MeasureAccountBusinessJpaRepository measureAccountBusinessJpaRepository;

    @Override
    public List<MeasureType> getActiveMeasureType() {
        return measureTypeJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public List<MeasureType> getActiveMeasureType(Long nodeBusinessId) {
        if (nodeBusinessId == null) {
            return getActiveMeasureType();
        }
        List<MeasureType> all = measureTypeJpaRepository.findAllOrderBySortOrderAsc();
        Map<String, Boolean> businessActive = measureTypeBusinessJpaRepository.findByNodeBusinessId(nodeBusinessId).stream()
                .collect(Collectors.toMap(MeasureTypeBusiness::getMeasureTypeCode, MeasureTypeBusiness::getIsActive));
        return all.stream()
                .filter(m -> businessActive.getOrDefault(m.getCode(), m.getIsActive()))
                .toList();
    }

    /** isActive: null = 전체, true = 활성만, false = 비활성만. nodeBusinessId 있으면 Fallback(비즈니스 → 마스터) 적용 후 필터. */
    @Override
    public List<MeasureType> getMeasureTypeByEffectiveActive(Long nodeBusinessId, Boolean isActive) {
        List<MeasureType> all = measureTypeJpaRepository.findAllOrderBySortOrderAsc();
        if (isActive == null) {
            return all; // 전체
        }
        if (nodeBusinessId == null) {
            return isActive
                    ? all.stream().filter(m -> Boolean.TRUE.equals(m.getIsActive())).toList()   // 활성만
                    : all.stream().filter(m -> !Boolean.TRUE.equals(m.getIsActive())).toList(); // 비활성만
        }
        // 비즈니스 Fallback 적용 후
        Map<String, Boolean> businessActive = measureTypeBusinessJpaRepository.findByNodeBusinessId(nodeBusinessId).stream()
                .collect(Collectors.toMap(MeasureTypeBusiness::getMeasureTypeCode, MeasureTypeBusiness::getIsActive));
        boolean wantActive = isActive;
        return all.stream()
                .filter(m -> businessActive.getOrDefault(m.getCode(), m.getIsActive()) == wantActive)
                .toList();
    }

    @Override
    public List<MeasureFrequency> getActiveMeasureFrequency() {
        return measureFrequencyJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public List<MeasureFrequency> getActiveMeasureFrequency(Long nodeBusinessId) {
        if (nodeBusinessId == null) {
            return getActiveMeasureFrequency();
        }
        List<MeasureFrequency> all = measureFrequencyJpaRepository.findAllOrderBySortOrderAsc();
        Map<String, Boolean> businessActive = measureFrequencyBusinessJpaRepository.findByNodeBusinessId(nodeBusinessId).stream()
                .collect(Collectors.toMap(MeasureFrequencyBusiness::getMeasureFrequencyCode, MeasureFrequencyBusiness::getIsActive));
        return all.stream()
                .filter(m -> businessActive.getOrDefault(m.getCode(), m.getIsActive()))
                .toList();
    }

    /** isActive: null = 전체, true = 활성만, false = 비활성만. nodeBusinessId 있으면 Fallback 적용 후 필터. */
    @Override
    public List<MeasureFrequency> getMeasureFrequencyByEffectiveActive(Long nodeBusinessId, Boolean isActive) {
        List<MeasureFrequency> all = measureFrequencyJpaRepository.findAllOrderBySortOrderAsc();
        if (isActive == null) {
            return all; // 전체
        }
        if (nodeBusinessId == null) {
            return isActive
                    ? all.stream().filter(m -> Boolean.TRUE.equals(m.getIsActive())).toList()   // 활성만
                    : all.stream().filter(m -> !Boolean.TRUE.equals(m.getIsActive())).toList(); // 비활성만
        }
        Map<String, Boolean> businessActive = measureFrequencyBusinessJpaRepository.findByNodeBusinessId(nodeBusinessId).stream()
                .collect(Collectors.toMap(MeasureFrequencyBusiness::getMeasureFrequencyCode, MeasureFrequencyBusiness::getIsActive));
        boolean wantActive = isActive;
        return all.stream()
                .filter(m -> businessActive.getOrDefault(m.getCode(), m.getIsActive()) == wantActive)
                .toList();
    }

    @Override
    public List<MeasureCustomized> getActiveMeasureCustomized() {
        return measureCustomizedJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public List<MeasureCustomized> getActiveMeasureCustomized(Long nodeBusinessId) {
        if (nodeBusinessId == null) {
            return getActiveMeasureCustomized();
        }
        List<MeasureCustomized> all = measureCustomizedJpaRepository.findAllOrderBySortOrderAsc();
        Map<String, Boolean> businessActive = measureCustomizedBusinessJpaRepository.findByNodeBusinessId(nodeBusinessId).stream()
                .collect(Collectors.toMap(MeasureCustomizedBusiness::getMeasureCustomizedCode, MeasureCustomizedBusiness::getIsActive));
        return all.stream()
                .filter(m -> businessActive.getOrDefault(m.getCode(), m.getIsActive()))
                .toList();
    }

    /** isActive: null = 전체, true = 활성만, false = 비활성만. nodeBusinessId 있으면 Fallback 적용 후 필터. */
    @Override
    public List<MeasureCustomized> getMeasureCustomizedByEffectiveActive(Long nodeBusinessId, Boolean isActive) {
        List<MeasureCustomized> all = measureCustomizedJpaRepository.findAllOrderBySortOrderAsc();
        if (isActive == null) {
            return all; // 전체
        }
        if (nodeBusinessId == null) {
            return isActive
                    ? all.stream().filter(m -> Boolean.TRUE.equals(m.getIsActive())).toList()   // 활성만
                    : all.stream().filter(m -> !Boolean.TRUE.equals(m.getIsActive())).toList(); // 비활성만
        }
        Map<String, Boolean> businessActive = measureCustomizedBusinessJpaRepository.findByNodeBusinessId(nodeBusinessId).stream()
                .collect(Collectors.toMap(MeasureCustomizedBusiness::getMeasureCustomizedCode, MeasureCustomizedBusiness::getIsActive));
        boolean wantActive = isActive;
        return all.stream()
                .filter(m -> businessActive.getOrDefault(m.getCode(), m.getIsActive()) == wantActive)
                .toList();
    }

    @Override
    public List<MeasureAccount> getActiveMeasureAccount() {
        return measureAccountJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public List<MeasureAccount> getActiveMeasureAccount(Long nodeBusinessId) {
        if (nodeBusinessId == null) {
            return getActiveMeasureAccount();
        }
        return filterMeasureAccountByEffectiveActive(nodeBusinessId, true);
    }

    @Override
    public List<MeasureAccount> getMeasureAccountByIsActive(Boolean isActive) {
        if (isActive == null) {
            return measureAccountJpaRepository.findAll(Sort.by("sortOrder"));
        }
        return isActive
                ? measureAccountJpaRepository.findByIsActiveTrueOrderBySortOrderAsc()
                : measureAccountJpaRepository.findByIsActiveFalseOrderBySortOrderAsc();
    }

    @Override
    public List<MeasureAccount> getMeasureAccountByIsActive(Boolean isActive, Long nodeBusinessId) {
        if (nodeBusinessId == null) {
            return getMeasureAccountByIsActive(isActive);
        }
        if (isActive == null) {
            return filterMeasureAccountByEffectiveActive(nodeBusinessId, null);
        }
        return filterMeasureAccountByEffectiveActive(nodeBusinessId, isActive);
    }

    /** activeFilter: null = 전체, true = 활성만, false = 비활성만. Fallback: measure_account_business 있으면 그 is_active, 없으면 마스터. */
    private List<MeasureAccount> filterMeasureAccountByEffectiveActive(Long nodeBusinessId, Boolean activeFilter) {
        List<MeasureAccount> all = measureAccountJpaRepository.findAll(Sort.by("sortOrder"));
        if (activeFilter == null) {
            return all; // 전체
        }
        Map<String, Boolean> businessActive = measureAccountBusinessJpaRepository.findByNodeBusinessId(nodeBusinessId).stream()
                .collect(Collectors.toMap(MeasureAccountBusiness::getMeasureAccountCode, MeasureAccountBusiness::getIsActive));
        boolean wantActive = activeFilter;
        return all.stream()
                .filter(m -> businessActive.getOrDefault(m.getCode(), m.getIsActive()) == wantActive)
                .toList();
    }

    @Override
    public Optional<MeasureType> findMeasureTypeByCode(String code) {
        Optional<MeasureType> r = measureTypeJpaRepository.findById(code);
        log.info("LookupTable byCode. kind=MeasureType, code={}, hit={}", code, r.isPresent());
        return r;
    }

    @Override
    public Optional<MeasureFrequency> findMeasureFrequencyByCode(String code) {
        Optional<MeasureFrequency> r = measureFrequencyJpaRepository.findById(code);
        log.info("LookupTable byCode. kind=MeasureFrequency, code={}, hit={}", code, r.isPresent());
        return r;
    }

    @Override
    public Optional<MeasureCustomized> findMeasureCustomizedByCode(String code) {
        Optional<MeasureCustomized> r = measureCustomizedJpaRepository.findById(code);
        log.info("LookupTable byCode. kind=MeasureCustomized, code={}, hit={}", code, r.isPresent());
        return r;
    }

    @Override
    public Optional<MeasureAccount> findMeasureAccountByCode(String code) {
        Optional<MeasureAccount> r = measureAccountJpaRepository.findById(code);
        log.info("LookupTable byCode. kind=MeasureAccount, code={}, hit={}", code, r.isPresent());
        return r;
    }

    @Override
    public Optional<MeasureType> findMeasureTypeByNameEn(String nameEn) {
        if (nameEn == null || nameEn.isBlank()) {
            return Optional.empty();
        }
        return measureTypeJpaRepository.findFirstByNameEnIgnoreCase(nameEn.trim());
    }

    @Override
    public Optional<MeasureFrequency> findMeasureFrequencyByNameEn(String nameEn) {
        if (nameEn == null || nameEn.isBlank()) {
            return Optional.empty();
        }
        return measureFrequencyJpaRepository.findFirstByNameEnIgnoreCase(nameEn.trim());
    }

    @Override
    public Optional<MeasureAccount> findMeasureAccountByNameEn(String nameEn) {
        if (nameEn == null || nameEn.isBlank()) {
            return Optional.empty();
        }
        return measureAccountJpaRepository.findFirstByNameEnIgnoreCase(nameEn.trim());
    }

    @Override
    public Map<String, MeasureAccount> findMeasureAccountsByCodes(Set<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return Map.of();
        }
        Map<String, MeasureAccount> map = measureAccountJpaRepository.findAllById(codes).stream()
                .collect(Collectors.toMap(MeasureAccount::getCode, a -> a));
        log.info("LookupTable byCodes. kind=MeasureAccount, requestedCount={}, resolvedCount={}", codes.size(), map.size());
        return map;
    }
}
