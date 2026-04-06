package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.entity.ComGroupCode;
import com.lge.winx.common.persistence.entity.CostCenter;
import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.entity.LegalEntity;
import java.util.List;
import java.util.Optional;

public interface ComCodeQueryPort {

    List<ComCode> findActiveCodesByGroupCode(String groupCode);

    List<ComCode> findActiveCodesByGroupCodeAndCodeIn(String groupCode, List<String> codes);

    Optional<ComCode> findCodeByGroupCodeAndNameEn(String groupCode, String nameEn);

    List<ComGroupCode> findAllActiveGroupCodes();

    List<LegalEntity> findActiveLegalEntities();

    List<CostCenter> findActiveCostCenters();

    List<Department> findActiveDepartments();

    Optional<Department> findDepartmentByCode(String code);

    /** position: position.name / position.name_en (언어별) */
    List<com.lge.winx.common.persistence.entity.Position> findActivePositions();

    Optional<LegalEntity> findLegalEntityByNameEn(String nameEn);

    Optional<CostCenter> findCostCenterByNameEn(String nameEn);

    List<LegalEntity> findLegalEntitiesByCodes(List<String> codes);

    List<CostCenter> findCostCentersByCodes(List<String> codes);

    /** name 또는 nameEn LIKE 검색으로 활성 department code 목록 조회. */
    List<String> findDepartmentCodesByNameContaining(String keyword);
}
