package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasurePeriod;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeManagementQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureCustomizedJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureFrequencyJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasurePeriodJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeJpaRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LookUpCodeManagementQueryAdapter implements LookUpCodeManagementQueryPort {

    private final MeasureTypeJpaRepository measureTypeJpaRepository;
    private final MeasureFrequencyJpaRepository measureFrequencyJpaRepository;
    private final MeasureCustomizedJpaRepository measureCustomizedJpaRepository;
    private final MeasureAccountJpaRepository measureAccountJpaRepository;
    private final MeasurePeriodJpaRepository measurePeriodJpaRepository;

    @Override
    public List<MeasureType> findAllMeasureTypeOrderBySortOrderAsc() {
        return measureTypeJpaRepository.findAll(Sort.by("sortOrder").ascending());
    }

    @Override
    public List<MeasureFrequency> findAllMeasureFrequencyOrderBySortOrderAsc() {
        return measureFrequencyJpaRepository.findAll(Sort.by("sortOrder").ascending());
    }

    @Override
    public List<MeasureCustomized> findAllMeasureCustomizedOrderBySortOrderAsc() {
        return measureCustomizedJpaRepository.findAll(Sort.by("sortOrder").ascending());
    }

    @Override
    public List<MeasureAccount> findAllMeasureAccountOrderBySortOrderAsc() {
        return measureAccountJpaRepository.findAll(Sort.by("sortOrder").ascending());
    }

    @Override
    public List<MeasurePeriod> findAllMeasurePeriodOrderByYearAsc() {
        return measurePeriodJpaRepository.findAll(Sort.by("year").ascending());
    }

    @Override
    public Page<MeasureType> findMeasureTypeForManagement(ManagementListFilter filter, Pageable pageable) {
        return measureTypeJpaRepository.findAll(specNameAndNameEnAndIsActive(MeasureType.class, filter), pageable);
    }

    @Override
    public Page<MeasureFrequency> findMeasureFrequencyForManagement(ManagementListFilter filter, Pageable pageable) {
        return measureFrequencyJpaRepository.findAll(specNameAndNameEnAndIsActive(MeasureFrequency.class, filter), pageable);
    }

    @Override
    public Page<MeasureCustomized> findMeasureCustomizedForManagement(ManagementListFilter filter, Pageable pageable) {
        return measureCustomizedJpaRepository.findAll(specNameAndIsActive(MeasureCustomized.class, filter), pageable);
    }

    @Override
    public Page<MeasureAccount> findMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable) {
        return measureAccountJpaRepository.findAll(specMeasureAccount(filter), pageable);
    }

    @Override
    public Page<MeasurePeriod> findMeasurePeriodForManagement(ManagementListFilter filter, Pageable pageable) {
        return measurePeriodJpaRepository.findAll(specYearAndIsActive(filter), pageable);
    }

    /** 한글명(name) / 영문명(nameEn) 키워드 + isActive 조건 (name/nameEn 있는 엔티티용) */
    private <E> Specification<E> specNameAndNameEnAndIsActive(Class<E> entityClass, ManagementListFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
                String like = "%" + filter.getKeyword().trim() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like.toLowerCase()),
                        cb.like(cb.lower(root.get("nameEn")), like.toLowerCase())
                ));
            }
            if (filter.getIsActive() != null) {
                predicates.add(cb.equal(root.get("isActive"), filter.getIsActive()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    /** 한글명(name)만 키워드 + isActive 조건 (MeasureCustomized용) */
    private <E> Specification<E> specNameAndIsActive(Class<E> entityClass, ManagementListFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
                String like = "%" + filter.getKeyword().trim() + "%";
                predicates.add(cb.like(cb.lower(root.get("name")), like.toLowerCase()));
            }
            if (filter.getIsActive() != null) {
                predicates.add(cb.equal(root.get("isActive"), filter.getIsActive()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    /** MeasureAccount: 키워드(한글명/영문명) + 부모 선택(parent_code) + 자식 선택(code) + 활성여부 */
    private Specification<MeasureAccount> specMeasureAccount(MeasureAccountListFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
                String like = "%" + filter.getKeyword().trim() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like.toLowerCase()),
                        cb.like(cb.lower(root.get("nameEn")), like.toLowerCase())
                ));
            }
            if (filter.getParentCode() != null && !filter.getParentCode().isBlank()) {
                predicates.add(cb.equal(root.get("parentCode"), filter.getParentCode().trim()));
            }
            if (filter.getChildCode() != null && !filter.getChildCode().isBlank()) {
                predicates.add(cb.equal(root.get("code"), filter.getChildCode().trim()));
            }
            if (filter.getIsActive() != null) {
                predicates.add(cb.equal(root.get("isActive"), filter.getIsActive()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    /** MeasurePeriod: year 키워드 + isActive (한글명/영문명 없음) */
    private Specification<MeasurePeriod> specYearAndIsActive(ManagementListFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
                String like = "%" + filter.getKeyword().trim() + "%";
                predicates.add(cb.like(root.get("year"), like));
            }
            if (filter.getIsActive() != null) {
                predicates.add(cb.equal(root.get("isActive"), filter.getIsActive()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
