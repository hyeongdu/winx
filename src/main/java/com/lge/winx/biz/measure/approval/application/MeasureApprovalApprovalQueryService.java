package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListItemDto;
import com.lge.winx.biz.measure.approval.application.mapper.ApprovalListItemMapper;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.common.enums.ComCodeGroup;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListQueryFilter;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRawItem;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApprovalQueryUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalListQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.shared.paging.PageSortUtil;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.HashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 전체 승인 요청 조회 Service (Approval Query).
 * <ul>
 *   <li>요청취소(02) 건은 Port/Repository 단에서 제외되어 조회됨.</li>
 *   <li>1) 사업 소속 검증: 요청의 businessId에 대해 context 사용자가 해당 사업에 속해 있는지 확인. 미소속이면 접근 거부.</li>
 *   <li>2) 권한 분기: 해당 사업에서 PMO 또는 Admin 역할이 하나라도 있으면 해당 사업 전체 승인 건 조회(restrictToMyMeasures=false).
 *       그 외(일반 사용자)는 본인이 measure_owner / module_leader / module_controller / board_coach 중 하나인 Measure에 대한 승인 건만 조회(restrictToMyMeasures=true).</li>
 *   <li>3) 정렬: requestDate 외 필드는 허용하지 않으며, 기본은 requestDate 내림차순.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureApprovalApprovalQueryService implements MeasureApprovalApprovalQueryUseCase {

    private final MeasureApprovalListQueryPort measureApprovalListQueryPort;
    private final UserBusinessQueryPort userBusinessQueryPort;
    private final UserQueryPort userQueryPort;
    private final ComCodeQueryUseCase comCodeQueryUseCase;

    /** com_code 명칭 조회 시 사용할 언어 (부서/직급 등). 추후 요청 또는 context에서 주입 가능 */
    private static final String LANG_KO = "ko";

    /** 정렬 허용 필드. 이 목록에 없는 property로 정렬 요청 시 검증 단계에서 예외 발생 */
    private static final List<String> ALLOWED_SORT_FIELDS = List.of("requestDate");

    @Override
    public Page<ApprovalListItemDto> getAllApprovals(ApprovalListRequest request, Pageable pageable) {
        Long contextUserId = ContextInfoUtil.getContextMemberNoToLong();
        Long businessId = request.getBusinessId();
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        // 조회 대상 measure는 반드시 해당 businessId 소속으로 한정됨 (Port/Repository에서 m.nodeBusinessId = :businessId 적용)
        // 해당 business에 속해있는 회원인지 확인
        Optional<String> roleCodeOpt = userBusinessQueryPort.findRoleCode(contextUserId, businessId);
        if (roleCodeOpt.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_BUSINESS_ACCESS_DENIED);
        }
        // admin,pmo는 business 기준 권한, 나머지는 각 measure의 권한 확인
        boolean isPmoOrAdmin = roleCodeOpt
                .filter(roleCode -> Role.PMO.getCode().equals(roleCode) || Role.ADMIN.getCode().equals(roleCode))
                .isPresent();
        PageSortUtil.validateSort(pageable, ALLOWED_SORT_FIELDS);
        ApprovalListQueryFilter filter = toFilter(request, businessId, contextUserId, isPmoOrAdmin);
        // 데이터 찾기 - 조건 필터링
        Page<ApprovalListRawItem> rawPage = measureApprovalListQueryPort.findAll(pageable, filter);
        List<ApprovalListRawItem> rawContent = rawPage.getContent();
        if (rawContent.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, 0L);
        }
        // user data 매칭해주기
        Set<Long> userIds = rawContent.stream()
                .flatMap(r -> Stream.of(r.getMeasureOwnerId(), r.getDisplayApproverUserId()))
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));
        List<ApprovalListItemDto> content = rawContent.stream()
                .map(raw -> ApprovalListItemMapper.toDto(raw, userMap))
                .toList();
        // user에서 코드만 가져온 뒤, com_code 명칭은 서비스에서 끼워넣기 (코드 테이블 분리 대비, DB 조인 회피)
        fillCodeNamesFromComCode(content);
        return new PageImpl<>(content, pageable, rawPage.getTotalElements());
    }

    /**
     * DTO에 채워진 부서/직급 코드를 com_code에서 조회한 명칭으로 치환.
     * user에서 코드만 가져오고, 코드 테이블 분리 시에도 DB 조인 없이 서비스에서 끼워넣기.
     */
    private void fillCodeNamesFromComCode(List<ApprovalListItemDto> content) {
        Map<String, String> deptCodeToName = new HashMap<>();
        comCodeQueryUseCase.getCodesByGroupCode(ComCodeGroup.DEPARTMENT_CODE.getGroupCode(), LANG_KO)
                .forEach(c -> deptCodeToName.put(c.getCode(), c.getName()));
        Map<String, String> positionCodeToName = new HashMap<>();
        comCodeQueryUseCase.getCodesByGroupCode(ComCodeGroup.POSITION_CODE.getGroupCode(), LANG_KO)
                .forEach(c -> positionCodeToName.put(c.getCode(), c.getName()));

        for (ApprovalListItemDto dto : content) {
            if (dto.getMeasureOwnerDepartment() != null) {
                dto.setMeasureOwnerDepartment(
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

    /**
     * API 요청 DTO와 권한 분기 결과를 조회용 필터로 변환.
     * <ul>
     *   <li>businessId는 단일 값으로 전달.</li>
     *   <li>approvalStatusCodes 제외한 필터(measureIds 등)는 전체 선택 시 클라이언트가 null로 보내므로 그대로 null 전달.</li>
     *   <li>approvalStatusCodes는 항상 배열에 값이 들어온 상태로 전달된다.</li>
     * </ul>
     */
    private static ApprovalListQueryFilter toFilter(ApprovalListRequest request,
                                                    Long businessId, Long contextUserId, boolean isPmoOrAdmin) {
        return ApprovalListQueryFilter.builder()
                .businessId(businessId)
                .contextUserId(contextUserId)
                .restrictToMyMeasures(!isPmoOrAdmin)
                .viewerIsPmoOrAdmin(isPmoOrAdmin)
                .measureIds(request.getMeasureIds())
                .measureOwnerIds(request.getMeasureOwnerIds())
                .approverIds(request.getApproverIds())
                .approvalTypeCodes(request.getApprovalTypeCodes())
                .approvalStatusCodes(request.getApprovalStatusCodes())
                .measureLevelCodes(request.getMeasureLevelCodes())
                .year(request.getYear())
                .build();
    }
}
