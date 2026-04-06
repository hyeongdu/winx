package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.entity.ComGroupCode;
import com.lge.winx.common.persistence.entity.CostCenter;
import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.ComCodeQueryPort;
import com.lge.winx.common.persistence.repository.ComCodeJpaRepository;
import com.lge.winx.common.persistence.repository.ComGroupCodeJpaRepository;
import com.lge.winx.common.persistence.repository.CostCenterJpaRepository;
import com.lge.winx.common.persistence.repository.DepartmentJpaRepository;
import com.lge.winx.common.persistence.repository.LegalEntityJpaRepository;
import com.lge.winx.common.persistence.repository.PositionJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ComCodeQueryAdapter implements ComCodeQueryPort {

    private final ComCodeJpaRepository comCodeJpaRepository;
    private final ComGroupCodeJpaRepository comGroupCodeJpaRepository;
    private final LegalEntityJpaRepository legalEntityJpaRepository;
    private final CostCenterJpaRepository costCenterJpaRepository;
    private final DepartmentJpaRepository departmentJpaRepository;
    private final PositionJpaRepository positionJpaRepository;

    @Override
    public List<ComCode> findActiveCodesByGroupCode(String groupCode) {
        return comCodeJpaRepository.findByGroupCodeAndIsActiveTrueOrderBySortOrderAsc(groupCode);
    }

    @Override
    public List<ComCode> findActiveCodesByGroupCodeAndCodeIn(String groupCode, List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return comCodeJpaRepository.findByGroupCodeAndCodeInAndIsActiveTrue(groupCode, codes);
    }

    @Override
    public Optional<ComCode> findCodeByGroupCodeAndNameEn(String groupCode, String nameEn) {
        if (groupCode == null || groupCode.isBlank() || nameEn == null || nameEn.isBlank()) {
            return Optional.empty();
        }
        return comCodeJpaRepository.findFirstByGroupCodeAndNameEnIgnoreCase(groupCode, nameEn.trim());
    }

    @Override
    public List<ComGroupCode> findAllActiveGroupCodes() {
        return comGroupCodeJpaRepository.findByIsActiveTrueOrderByGroupCodeAsc();
    }

    @Override
    public List<LegalEntity> findActiveLegalEntities() {
        return legalEntityJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public List<CostCenter> findActiveCostCenters() {
        return costCenterJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public List<Department> findActiveDepartments() {
        return departmentJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public List<Position> findActivePositions() {
        return positionJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public Optional<Department> findDepartmentByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return departmentJpaRepository.findById(code);
    }
    @Override
    public Optional<LegalEntity> findLegalEntityByNameEn(String nameEn) {
        if (nameEn == null || nameEn.isBlank()) {
            return Optional.empty();
        }
        return legalEntityJpaRepository.findFirstByNameEnIgnoreCase(nameEn.trim());
    }

    @Override
    public Optional<CostCenter> findCostCenterByNameEn(String nameEn) {
        if (nameEn == null || nameEn.isBlank()) {
            return Optional.empty();
        }
        return costCenterJpaRepository.findFirstByNameEnIgnoreCase(nameEn.trim());
    }

    @Override
    public List<LegalEntity> findLegalEntitiesByCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return legalEntityJpaRepository.findByCodeIn(codes);
    }

    @Override
    public List<CostCenter> findCostCentersByCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return costCenterJpaRepository.findByCodeIn(codes);
    }

    @Override
    public List<String> findDepartmentCodesByNameContaining(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        return departmentJpaRepository.findCodesByNameContaining(keyword.trim());
    }
}
