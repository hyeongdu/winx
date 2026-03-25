package com.lge.winx.biz.measure.approval.application.component;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListItemDto;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRawItem;
import com.lge.winx.biz.measure.approval.application.mapper.ApprovalListItemMapper;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 승인 목록 RawItem → DTO 보강 공통 로직.
 * <p>
 * 사용자 ID로 이름·직급·부서 조회 및 ComCode 기반 코드명 치환을 수행.
 * Query 서비스와 Export 서비스에서 동일하게 주입해 사용.
 * </p>
 */
@Component
@RequiredArgsConstructor
public class ApprovalListItemEnricher {

    private final UserQueryPort userQueryPort;
    private final ComCodeQueryUseCase comCodeQueryUseCase;

    /**
     * RawItem 목록을 사용자·ComCode 보강이 적용된 DTO 목록으로 변환.
     *
     * @param rawContent Port에서 조회한 원시 행 목록
     * @param lang       ko/en (null/공백이면 ko 기본)
     * @return 보강된 ApprovalListItemDto 목록
     */
    public List<ApprovalListItemDto> enrich(List<ApprovalListRawItem> rawContent, String lang) {
        if (rawContent == null || rawContent.isEmpty()) {
            return List.of();
        }
        String resolvedLang = resolveLangOrDefault(lang);
        Set<Long> userIds = rawContent.stream()
                .flatMap(r -> Stream.of(r.getMeasureOwnerId(), r.getDisplayApproverUserId()))
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));
        List<ApprovalListItemDto> content = rawContent.stream()
                .map(raw -> ApprovalListItemMapper.toDto(raw, userMap, resolvedLang))
                .toList();
        fillCodeNamesFromComCode(content, resolvedLang);
        return content;
    }

    /** DTO에 채워진 부서/직급 코드를 명칭으로 치환.
     *  - 부서명: department.name / department.name_en
     *  - 직급명: position.name / position.name_en
     */
    private void fillCodeNamesFromComCode(List<ApprovalListItemDto> content, String lang) {
        Map<String, String> deptCodeToName = new HashMap<>();
        comCodeQueryUseCase.getDepartment(lang)
                .forEach(d -> deptCodeToName.put(d.getCode(), d.getName()));
        Map<String, String> positionCodeToName = new HashMap<>();
        comCodeQueryUseCase.getPositions(lang)
                .forEach(p -> positionCodeToName.put(p.getCode(), p.getName()));

        for (ApprovalListItemDto dto : content) {
            // measureDepartmentCode는 "코드"로 유지하고, measureDepartmentName에 언어별 명칭을 주입
            if (dto.getMeasureDepartmentCode() != null) {
                dto.setMeasureDepartmentName(
                        deptCodeToName.getOrDefault(dto.getMeasureDepartmentCode(), dto.getMeasureDepartmentCode()));
            }
            // measureOwnerDepartment는 "코드"로 유지하고, departmentName에 언어별 명칭을 주입
            if (dto.getMeasureOwnerDepartment() != null) {
                dto.setDepartmentName(
                        deptCodeToName.getOrDefault(dto.getMeasureOwnerDepartment(), dto.getMeasureOwnerDepartment()));
            }
            if (dto.getMeasureOwnerTitleCode() != null) {
                dto.setMeasureOwnerTitleName(
                        positionCodeToName.getOrDefault(dto.getMeasureOwnerTitleCode(), null));
            }
            if (dto.getCurrentApproverTitleCode() != null) {
                dto.setCurrentApproverTitleName(
                        positionCodeToName.getOrDefault(dto.getCurrentApproverTitleCode(), null));
            }
        }
    }

    private static String resolveLangOrDefault(String lang) {
        if (lang == null || lang.isBlank()) {
            return "ko";
        }
        return lang;
    }
}
