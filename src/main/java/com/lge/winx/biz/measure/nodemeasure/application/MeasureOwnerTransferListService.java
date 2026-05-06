package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.approval.application.dto.MeasureOwnerTransferApprovalItemDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureOwnerTransferApprovalInfoUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferListResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureOwnerTransferListUseCase;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureOwnerTransferListItemDto;
import com.lge.winx.biz.measure.shared.persistence.dto.OwnerTransferListFilter;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.shared.paging.PageSortUtil;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 소유자 이관 대상 목록 조회 UseCase 구현.
 * <p>
 * One service = one use case.
 * 요청자가 PMO/ADMIN이면 해당 사업의 IS_ACTIVE=TRUE인 Measure 전체, 그 외에는 contextUser가 measureOwnerId인 Measure만.
 * Approval 정보는 approval 패키지 port로 조회(measureOwner null로 필터 없이) 후 여기서 조합.
 * Measure Owner 정보는 user 쪽 호출 후 여기서 조합.
 * </p>
 *
 * <h3>getList() 전체 흐름</h3>
 * <ol>
 *   <li><b>권한 결정</b> 요청자·사업 ID로 사업 소속 검증 후, PMO/ADMIN 여부에 따라 "전체 Measure" vs "본인 Owner Measure만" 플래그 결정.</li>
 *   <li><b>노드 → initiativeIds</b> request의 nodeType/nodeId가 있으면, 해당 노드(모듈/워크스트림/프로젝트/이니셔티브)에 속한 Initiative ID 목록을 먼저 조회. 없으면 null(필터 없음). initiativeIds가 빈 목록이면 곧바로 빈 페이지 반환.</li>
 *   <li><b>컨텍스트 선조회(노드 필터 있을 때만)</b> initiativeIds가 있으면, 그 Initiative들에 대한 모듈/워크스트림/프로젝트/이니셔티브 명칭(컨텍스트)을 미리 조회해 둠. 노드 필터 없으면 이 단계는 생략.</li>
 *   <li><b>Measure 페이징 조회</b> keyword, initiativeIds, 권한 플래그로 Measure 목록 페이징 조회.</li>
 *   <li><b>응답용 컨텍스트 확정</b> 노드 필터로 미리 조회한 컨텍스트가 있으면 그대로 쓰고, 없으면 이번에 조회한 Measure 목록에 나온 initiativeId들로만 컨텍스트 조회.</li>
 *   <li><b>승인·Owner 명칭 조회</b> Measure ID 목록으로 권한이관 승인 정보, measureOwnerId 목록으로 사용자 명칭 일괄 조회.</li>
 *   <li><b>응답 매핑</b> Measure DTO + 컨텍스트·승인·Owner 명칭을 합쳐서 MeasureOwnerTransferListResponse 페이지로 반환.</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureOwnerTransferListService implements MeasureOwnerTransferListUseCase {

    /** 정렬 허용 필드 (이 외 필드로 정렬 요청 시 검증 실패) */
    private static final List<String> ALLOWED_SORT_FIELDS = List.of("regDtm", "updDtm", "trackingId", "name", "measureLevelCode");

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final InitiativeContextQueryPort initiativeContextQueryPort;
    private final UserQueryPort userQueryPort;
    private final MeasureOwnerTransferApprovalInfoUseCase measureOwnerTransferApprovalInfoUseCase;
    private final ComCodeQueryUseCase comCodeQueryUseCase;

    @Override
    public Page<MeasureOwnerTransferListResponse> getList(MeasureOwnerTransferListRequest request) {
        // 요청자 ID 및 사업 ID
        Long contextUserId = ContextInfoUtil.getContextMemberNoToLong();
        Long nodeBusinessId = request.getNodeBusinessId();

        // 사업 소속·역할 검증 후, PMO/ADMIN이면 전체·아니면 본인 Measure만 조회할지 플래그 결정
        boolean restrictToContextUser = resolveRestrictToContextUser(contextUserId, nodeBusinessId);

        // application 단에서 노드 정보로 필터링할 initiative ID 목록 먼저 조회 (node ID 없으면 null = 필터 없음)
        List<Long> initiativeIds = resolveInitiativeIdsByNode(request, nodeBusinessId);
        if (initiativeIds != null && initiativeIds.isEmpty()) {
            Pageable pageable = toPageable(request);
            return new org.springframework.data.domain.PageImpl<>(List.of(), pageable, 0L);
        }

        // initiativeIds가 주어졌으면 해당 initiative들의 컨텍스트(모듈/워크스트림/프로젝트/이니셔티브 명) 먼저 조회
        Map<Long, InitiativeContextDto> contextByInitiativeIdOrNull = initiativeIds != null
                ? initiativeContextQueryPort.findContextsByInitiativeIds(initiativeIds)
                : null;

        // keyword가 있으면 owner name 검색을 위해 사용자 ID 목록 사전 조회
        String keyword = request.getKeyword() != null && !request.getKeyword().isBlank()
                ? request.getKeyword().trim() : null;
        List<Long> keywordOwnerIds = keyword != null
                ? userQueryPort.findIdsByNameContaining(keyword) : null;

        // keyword, initiativeIds, 권한 플래그를 반영한 조회 필터 생성
        OwnerTransferListFilter filter = buildFilter(request, nodeBusinessId, contextUserId, restrictToContextUser,
                initiativeIds, keyword, keywordOwnerIds);

        // page/size/sort 파싱 및 정렬 필드 검증
        Pageable pageable = toPageable(request);
        PageSortUtil.validateSort(pageable, ALLOWED_SORT_FIELDS);

        // Measure 목록 페이징 조회 (isActive=true, 권한·keyword·initiativeIds 적용)
        Page<MeasureOwnerTransferListItemDto> page = nodeMeasureQueryPort.findForOwnerTransferList(pageable, filter);
        List<MeasureOwnerTransferListItemDto> content = page.getContent();

        // 결과 없으면 빈 페이지 반환
        if (content.isEmpty()) {
            return new org.springframework.data.domain.PageImpl<>(List.of(), pageable, 0L);
        }

        // [응답용 컨텍스트 확정] 노드 필터가 있었으면 이미 조회한 contextByInitiativeIdOrNull 사용,
        // 없었으면 이번 Measure 목록(content)에 등장한 initiativeId들로만 컨텍스트 조회 후 사용.
        final Map<Long, InitiativeContextDto> contextByInitiativeId = (contextByInitiativeIdOrNull != null)
                ? contextByInitiativeIdOrNull
                : fetchInitiativeContexts(content);
        // 권한이관 승인 정보(measureId → 승인상태·승인ID·요청중 여부) 일괄 조회
        Map<Long, MeasureOwnerTransferApprovalItemDto> approvalByMeasureId = fetchApprovalByMeasureId(nodeBusinessId, content);
        // 현재 Owner 사용자 정보(measureOwnerId → User) 일괄 조회
        Map<Long, User> ownerUserMap = fetchOwnerUsers(content);
        // 직책 코드 → 직책 명 매핑
        String resolvedLang = (request.getLang() != null && !request.getLang().isBlank()) ? request.getLang() : "ko";
        Map<String, String> positionCodeToName = comCodeQueryUseCase.getPositions(resolvedLang).stream()
                .collect(Collectors.toMap(p -> p.getCode(), p -> p.getName(), (a, b) -> a));

        // DTO + 보강 데이터를 조합하여 응답 페이지로 매핑
        return page.map(dto -> toResponse(dto, contextByInitiativeId, approvalByMeasureId.get(dto.getId()),
                ownerUserMap, positionCodeToName));
    }

    /** request의 moduleId/workstreamId/projectId/initiativeId로 필터링할 Initiative ID 목록 조회. 모두 null이면 null(필터 미적용). */
    private List<Long> resolveInitiativeIdsByNode(MeasureOwnerTransferListRequest request, Long nodeBusinessId) {
        return initiativeContextQueryPort.findInitiativeIdsByNode(
                nodeBusinessId,
                request.getModuleId(),
                request.getWorkstreamId(),
                request.getProjectId(),
                request.getInitiativeId());
    }

    /** 사업 소속·역할 검증. 미소속 시 예외. PMO/ADMIN이면 false(전체), 아니면 true(본인 Measure만). */
    private boolean resolveRestrictToContextUser(Long contextUserId, Long nodeBusinessId) {
        Role role = userBusinessRoleResolver.findRole(contextUserId, nodeBusinessId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_BUSINESS_ACCESS_DENIED));
        return role != Role.PMO && role != Role.ADMIN;
    }

    /** request + 권한 플래그 + initiativeIds + keywordOwnerIds로 Persistence 조회용 필터 생성. */
    private OwnerTransferListFilter buildFilter(MeasureOwnerTransferListRequest request, Long nodeBusinessId,
            Long contextUserId, boolean restrictToContextUser, List<Long> initiativeIds,
            String keyword, List<Long> keywordOwnerIds) {
        return OwnerTransferListFilter.builder()
                .nodeBusinessId(nodeBusinessId)
                .keyword(keyword)
                .initiativeIds(initiativeIds)
                .keywordOwnerIds(keywordOwnerIds)
                .restrictToContextUser(restrictToContextUser)
                .contextUserId(contextUserId)
                .build();
    }

    /** Measure 목록의 initiativeId로 모듈/워크스트림/프로젝트/이니셔티브 명칭 일괄 조회. */
    private Map<Long, InitiativeContextDto> fetchInitiativeContexts(List<MeasureOwnerTransferListItemDto> content) {
        List<Long> initiativeIds = content.stream()
                .map(MeasureOwnerTransferListItemDto::getNodeInitiativeId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return initiativeContextQueryPort.findContextsByInitiativeIds(initiativeIds);
    }

    /** Measure ID 목록으로 권한이관 승인 정보 일괄 조회 (measureOwner=null). */
    private Map<Long, MeasureOwnerTransferApprovalItemDto> fetchApprovalByMeasureId(Long nodeBusinessId,
            List<MeasureOwnerTransferListItemDto> content) {
        List<Long> measureIds = content.stream().map(MeasureOwnerTransferListItemDto::getId).toList();
        return measureOwnerTransferApprovalInfoUseCase.getApprovalInfo(
                nodeBusinessId, ComApprovalTypeCode.AUTHORITY_TRANSFER.getCode(), measureIds, null);
    }

    /** Measure 목록의 measureOwnerId로 사용자 정보 일괄 조회 (이름·직책 코드 포함). */
    private Map<Long, User> fetchOwnerUsers(List<MeasureOwnerTransferListItemDto> content) {
        List<Long> ownerIds = content.stream()
                .map(MeasureOwnerTransferListItemDto::getMeasureOwnerId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return userQueryPort.findAllById(ownerIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));
    }

    /** 요청의 page/size/sort를 Spring Pageable로 변환 (기본: page=0, size=20) */
    private Pageable toPageable(MeasureOwnerTransferListRequest request) {
        int page = request.getPage() != null ? request.getPage() : 0;
        int size = request.getSize() != null && request.getSize() > 0 ? request.getSize() : 20;
        Sort sort = parseSort(request.getSort());
        return PageRequest.of(page, size, sort);
    }

    /** 정렬 문자열(예: "regDtm,desc")을 Sort로 파싱. 미입력 시 regDtm 내림차순 */
    private Sort parseSort(String sortStr) {
        if (sortStr == null || sortStr.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "regDtm");
        }
        String[] parts = sortStr.split(",", 2);
        String property = parts[0].trim();
        Sort.Direction direction = (parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim()))
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return Sort.by(direction, property);
    }

    /** 한 건 DTO + 보강 데이터를 API 응답으로 조합. */
    private MeasureOwnerTransferListResponse toResponse(
            MeasureOwnerTransferListItemDto dto,
            Map<Long, InitiativeContextDto> contextByInitiativeId,
            MeasureOwnerTransferApprovalItemDto approval,
            Map<Long, User> ownerUserMap,
            Map<String, String> positionCodeToName) {
        MeasureOwnerTransferListResponse res = new MeasureOwnerTransferListResponse();
        fillMeasureBasicInfo(res, dto, ownerUserMap, positionCodeToName);
        fillContextNames(res, dto, contextByInitiativeId);
        fillApprovalInfo(res, approval);
        return res;
    }

    private void fillMeasureBasicInfo(MeasureOwnerTransferListResponse res, MeasureOwnerTransferListItemDto dto,
            Map<Long, User> ownerUserMap, Map<String, String> positionCodeToName) {
        res.setMeasureId(dto.getId());
        res.setMeasureTrackingId(dto.getTrackingId());
        res.setMeasureName(dto.getName());
        res.setCurrentOwnerId(dto.getMeasureOwnerId());
        User owner = dto.getMeasureOwnerId() != null ? ownerUserMap.get(dto.getMeasureOwnerId()) : null;
        if (owner != null) {
            res.setCurrentOwnerName(owner.getName());
            res.setCurrentOwnerPositionCode(owner.getPositionCode());
            res.setCurrentOwnerPositionName(owner.getPositionCode() != null
                    ? positionCodeToName.get(owner.getPositionCode()) : null);
        }
        res.setMeasureLevelCode(dto.getMeasureLevelCode());
        res.setGateLevelName(dto.getMeasureLevelCode() != null && !dto.getMeasureLevelCode().isBlank()
                ? MeasureLevelCode.fromCode(dto.getMeasureLevelCode()).getGateLevelName()
                : null);
        res.setMeasureStatusCode(dto.getMeasureStatusCode());
        res.setMeasureStatusName(dto.getMeasureStatusCode() != null && !dto.getMeasureStatusCode().isBlank()
                ? ComMeasureStatusCode.fromCode(dto.getMeasureStatusCode()).getName()
                : null);
        res.setIsSecure(dto.getIsSecure());
    }

    private void fillContextNames(MeasureOwnerTransferListResponse res, MeasureOwnerTransferListItemDto dto,
            Map<Long, InitiativeContextDto> contextByInitiativeId) {
        InitiativeContextDto ctx = dto.getNodeInitiativeId() != null
                ? contextByInitiativeId.get(dto.getNodeInitiativeId())
                : null;
        if (ctx != null) {
            res.setModuleName(ctx.getModuleName());
            res.setWorkstreamName(ctx.getWorkstreamName());
            res.setProjectName(ctx.getProjectName());
            res.setInitiativeName(ctx.getInitiativeName());
        }
    }

    private void fillApprovalInfo(MeasureOwnerTransferListResponse res, MeasureOwnerTransferApprovalItemDto approval) {
        if (approval != null) {
            res.setApprovalStatusCode(approval.getApprovalStatusCode());
            res.setApprovalStatusName(approval.getApprovalStatusName());
            res.setApprovalId(approval.getApprovalId());
            res.setOwnerTransferRequest(approval.isRequestPending());
        } else {
            res.setOwnerTransferRequest(false);
        }
    }
}
