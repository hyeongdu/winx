package com.lge.winx.common.application.port;

import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.api.dto.ComGroupCodeResponse;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ComCodeQueryUseCase {

    List<ComCodeResponse> getCodesByGroupCode(String groupCode, String lang);

    List<ComGroupCodeResponse> getGroupCodes(String lang);

    List<ComCodeResponse> getLegalEntity(String lang);

    List<ComCodeResponse> getCostCenter(String lang);

    List<ComCodeResponse> getDepartment(String lang);

    /** position: position.name / position.name_en (언어별). */
    List<ComCodeResponse> getPositions(String lang);

    ComCodeResponse getLegalEntityByCode(String code, String lang);

    ComCodeResponse getCostCenterByCode(String code, String lang);

    ComCodeResponse getDepartmentByCode(String code, String lang);

    /** com_code: group_code + name_en으로 code 조회 (Mass Upload 영문 → code). */
    Optional<String> getCodeByGroupCodeAndNameEn(String groupCode, String nameEn);

    /** legal_entity: name_en으로 code 조회. */
    Optional<String> getLegalEntityCodeByNameEn(String nameEn);

    /** cost_center: name_en으로 code 조회. */
    Optional<String> getCostCenterCodeByNameEn(String nameEn);

    /** legal_entity 전체 list 조회 후 name_en → code 맵 반환 (Mass Upload 한 번에 조회 후 맵 비교용). */
    Map<String, String> getLegalEntityNameEnToCodeMap();

    /** cost_center 전체 list 조회 후 name_en → code 맵 반환. */
    Map<String, String> getCostCenterNameEnToCodeMap();

    /** com_code task_status_code 그룹 list 조회 후 name_en → code 맵 반환. */
    Map<String, String> getTaskStatusNameEnToCodeMap();

    /** name 또는 nameEn LIKE 검색으로 활성 department code 목록 조회. */
    List<String> findDepartmentCodesByNameContaining(String keyword);
}
