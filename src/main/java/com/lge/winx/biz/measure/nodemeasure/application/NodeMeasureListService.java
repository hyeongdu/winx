package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.approval.application.dto.MeasureListApprovalInfoDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureListApprovalInfoUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureListUseCase;
import com.lge.winx.biz.measure.shared.persistence.dto.AnnualPotentialDto;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureSubmissionBriefDto;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureTaskBriefDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailRepository;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.biz.measure.potential.application.common.PotentialDataConvertWithFx;
import com.lge.winx.biz.measure.potential.application.common.PotentialMonthlyTotalUtil;
import com.lge.winx.biz.measure.potential.application.dto.PotentialDetailAmounts;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.shared.paging.PageSortUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.lge.winx.biz.measure.dashboard.api.dto.SubmissionStatus.NOT_SUBMITTED;
import static com.lge.winx.biz.measure.dashboard.api.dto.SubmissionStatus.SUBMITTED;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeMeasureListService implements NodeMeasureListUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final UserQueryPort userQueryPort;
    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final MeasureListApprovalInfoUseCase measureListApprovalInfoUseCase;
    private final ComCodeQueryUseCase comCodeQueryUseCase;
    private final MeasurePotentialDetailRepository measurePotentialDetailRepository;
    private final PotentialDataConvertWithFx potentialDataConvertWithFx;

    private static final List<String> ALLOWED_SORT_FIELDS = List.of(
            "regDtm", "name", "trackingId", "measureLevelCode", "measureStatusCode",
            "updDtm", "submission", "tasks.action", "tasks.startDate", "tasks.endDate", "tasks.days"
    );

    @Override
    public Page<NodeMeasureListResponse> getMeasures(NodeMeasureListRequest request) {

        String userId = ContextInfoUtil.getContextUser().id();
        Long userIdLong = Long.parseLong(userId);
        log.info("USER: {}, REQ:{}", userId, request);

        // 1. status 코드 유효성 검증
        if (request.getStatus() != null) {
            ComMeasureStatusCode.fromCode(request.getStatus());
        }

        var pageable = PageRequest.of(request.getPage(), request.getSize(), parseSort(request.getSort()));
        PageSortUtil.validateSort(pageable, ALLOWED_SORT_FIELDS);

        // 2. keyword 있으면 owner 이름 / 부서명으로 사전 ID 조회
        List<Long> ownerKeywordIds = null;
        List<String> departmentKeywordCodes = null;
        if (request.getKeyword() != null && !request.getKeyword().isBlank()) {
            String keyword = request.getKeyword().trim();
            ownerKeywordIds = userQueryPort.findIdsByNameContaining(keyword);
            departmentKeywordCodes = comCodeQueryUseCase.findDepartmentCodesByNameContaining(keyword);
        }

        // 3. NodeMeasureQueryPort.findAll() → 필터·페이징 적용 목록 조회
        Page<NodeMeasureListItemDto> page = nodeMeasureQueryPort.findAll(pageable, request, ownerKeywordIds, departmentKeywordCodes);
        log.debug("page:{}", page.getContent().toString());

        // 4. Owner 정보 일괄 조회 (이름, 직급, 부서)
        List<Long> ownerIds = page.getContent().stream()
                .map(NodeMeasureListItemDto::getMeasureOwnerId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        List<User> owners = userQueryPort.findAllById(ownerIds);
        Map<Long, String> ownerNameMap = owners.stream()
                .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));

        Map<String, String> positionNameMap = comCodeQueryUseCase.getPositions(request.getLang()).stream()
                .collect(Collectors.toMap(ComCodeResponse::getCode, ComCodeResponse::getName, (a, b) -> a));
        Map<Long, String> ownerPositionNameMap = owners.stream()
                .filter(u -> u.getPositionCode() != null)
                .collect(Collectors.toMap(User::getId, u -> positionNameMap.getOrDefault(u.getPositionCode(), ""), (a, b) -> a));

        Map<Long, String> ownerDepartmentCodeMap = owners.stream()
                .filter(u -> u.getDepartmentCode() != null)
                .collect(Collectors.toMap(User::getId, User::getDepartmentCode, (a, b) -> a));

        // 5. MeasureListApprovalInfoUseCase.getApprovalInfo() → 승인 정보 Map 구성
        Map<Long, MeasureListApprovalInfoDto> measureApprovalInfo = measureListApprovalInfoUseCase.getApprovalInfo(
                        page.getContent()).stream()
                .collect(Collectors.toMap(MeasureListApprovalInfoDto::getMeasureId, dto -> dto));

        // 6. year 파라미터 있으면 연간 Potential 합산 (non-KRW는 환율 적용 후 KRW 변환)
        Map<Long, Long> annualPotentialMap = buildAnnualPotentialMap(page.getContent(), request.getYear(), request.getBusinessId());

        // 7. UserBusinessRoleResolver.isPmoOrAdmin() → canSubmit 권한 판단
        boolean isPmoOrAdmin = userBusinessRoleResolver.isPmoOrAdmin(userIdLong, request.getBusinessId());

        // 8. NodeMeasureListResponse 매핑 후 Page 반환
        return page.map(dto -> toResponse(dto, ownerNameMap, ownerPositionNameMap, ownerDepartmentCodeMap, measureApprovalInfo, annualPotentialMap, request.getLang(), isPmoOrAdmin, userIdLong));
    }

    private void validateFilters(NodeMeasureListRequest request) {
        if (request.getWorkstreamId() != null && request.getModuleId() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "moduleId is required when workstreamId is provided.");
        }
        if (request.getProjectId() != null && request.getModuleId() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "moduleId is required when projectId is provided.");
        }
        if (request.getInitiativeId() != null) {
            if (request.getModuleId() == null) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "moduleId is required when initiativeId is provided.");
            }
            if (request.getWorkstreamId() == null && request.getProjectId() == null) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "workstreamId or projectId is required when initiativeId is provided.");
            }
        }
    }

    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "regDtm");
        }
        String[] parts = sort.split(",", 2);
        String property = parts[0].trim();
        Sort.Direction direction =
                (parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim()))
                        ? Sort.Direction.ASC
                        : Sort.Direction.DESC;
        return Sort.by(direction, property);
    }

    private Map<Long, Long> buildAnnualPotentialMap(List<NodeMeasureListItemDto> content, Integer year, Long nodeBusinessId) {
        log.info("year: {}, content: {}",year, content);

        if (year == null || content.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> currencyByMeasureId = content.stream()
                .collect(Collectors.toMap(NodeMeasureListItemDto::getId, NodeMeasureListItemDto::getCurrencyCode));

        List<Long> measureIds = content.stream().map(NodeMeasureListItemDto::getId).toList();
        List<AnnualPotentialDto> rawList = measurePotentialDetailRepository
                .sumTotalAmountByNodeMeasureIdsAndYear(measureIds, year,
                        MeasureAccountExcludedFromManagement.OPERATING_INCOME_EXCLUDED_CODES);

        log.info("rawList: {}", rawList);

        // KRW: 월별 합산. non-KRW: currency별로 그룹화 후 convertList로 월별 환율 적용
        Map<Long, Long> result = new HashMap<>();
        Map<String, List<AnnualPotentialDto>> nonKrwByCurrency = new HashMap<>();

        for (AnnualPotentialDto dto : rawList) {
            String currency = currencyByMeasureId.get(dto.getNodeMeasureId());
            if (CurrencyCode.KRW == CurrencyCode.fromCode(currency)) {
                BigDecimal total = PotentialMonthlyTotalUtil.sumMonthly(toDetailAmounts(dto, year));
                result.put(dto.getNodeMeasureId(), total != null ? total.setScale(0, RoundingMode.HALF_UP).longValue() : null);
            } else {
                nonKrwByCurrency.computeIfAbsent(currency, k -> new ArrayList<>()).add(dto);
            }
        }

        // non-KRW: currency별로 convertList 한 번 호출 후 KRW totalAmount 추출
        for (Map.Entry<String, List<AnnualPotentialDto>> entry : nonKrwByCurrency.entrySet()) {
            String currency = entry.getKey();
            List<AnnualPotentialDto> dtos = entry.getValue();
            List<PotentialDetailAmounts> inputList = dtos.stream()
                    .map(dto -> toDetailAmounts(dto, year))
                    .toList();
            List<PotentialDetailAmounts> converted = potentialDataConvertWithFx
                    .convertList(inputList, nodeBusinessId, currency, CurrencyCode.KRW.getCode());
            for (int i = 0; i < dtos.size(); i++) {
                BigDecimal total = converted.get(i).getTotalAmount();
                result.put(dtos.get(i).getNodeMeasureId(),
                        total != null ? total.setScale(0, RoundingMode.HALF_UP).longValue() : null);
            }
        }
        return result;
    }

    private PotentialDetailAmounts toDetailAmounts(AnnualPotentialDto dto, Integer year) {
        return PotentialDetailAmounts.builder()
                .id(dto.getNodeMeasureId())
                .year(year)
                .amountJan(dto.getAmountJan())
                .amountFeb(dto.getAmountFeb())
                .amountMar(dto.getAmountMar())
                .amountApr(dto.getAmountApr())
                .amountMay(dto.getAmountMay())
                .amountJun(dto.getAmountJun())
                .amountJul(dto.getAmountJul())
                .amountAug(dto.getAmountAug())
                .amountSep(dto.getAmountSep())
                .amountOct(dto.getAmountOct())
                .amountNov(dto.getAmountNov())
                .amountDec(dto.getAmountDec())
                .build();
    }

    private NodeMeasureListResponse toResponse(NodeMeasureListItemDto dto, Map<Long, String> ownerNameMap, Map<Long, String> ownerPositionNameMap, Map<Long, String> ownerDepartmentCodeMap, Map<Long, MeasureListApprovalInfoDto> approvalInfo, Map<Long, Long> annualPotentialMap, String lang, boolean isPmoOrAdmin, Long currentUserId) {
        NodeMeasureListResponse response = new NodeMeasureListResponse();
        response.setId(dto.getId());
        response.setTrackingId(dto.getTrackingId());
        response.setName(dto.getName());

        response.setStatus(toMeasureStatusName(dto.getMeasureStatusCode()));
        String deptCode = dto.getDepartmentCode() != null
                ? dto.getDepartmentCode()
                : ownerDepartmentCodeMap.get(dto.getMeasureOwnerId());
        response.setDepartment(resolveDepartment(deptCode, lang));
        response.setApprovalInfo(toApprovalInfo(dto, approvalInfo.get(dto.getId())));
        response.setMeasureOwner(dto.getMeasureOwnerId() != null
                ? ownerNameMap.get(dto.getMeasureOwnerId())
                : null);
        response.setMeasureOwnerPosition(dto.getMeasureOwnerId() != null
                ? ownerPositionNameMap.get(dto.getMeasureOwnerId())
                : null);
        response.setSubmission(toSubmissionResponse(dto.getMeasureLevelCode(), dto.getMeasureStatusCode(), dto.getSubmission()));
        response.setAnnualPotential(annualPotentialMap.get(dto.getId()));
        response.setUpdDtm(dto.getUpdDtm());
        response.setCanSubmit(isPmoOrAdmin || currentUserId.equals(dto.getMeasureOwnerId()));
        response.setIsSecure(dto.getIsSecure());
        response.setTasks(dto.getTasks() == null || dto.getTasks().isEmpty()
                ? null
                : toTaskResponse(dto.getTasks().get(0)));
        return response;
    }

    private NodeMeasureListResponse.ApprovalInfo toApprovalInfo(NodeMeasureListItemDto dto, MeasureListApprovalInfoDto approvalInfo) {
        NodeMeasureListResponse.ApprovalInfo info = new NodeMeasureListResponse.ApprovalInfo();


        info.setLevelCode(toGateLevel(dto.getMeasureLevelCode()));
        if (approvalInfo != null && approvalInfo.getLevelApprovalDtm() != null) {
            info.setDate(approvalInfo.getLevelApprovalDtm().toLocalDate());
        } else {
            info.setDate(dto.getRegDtm().toLocalDate());
        }
        return info;
    }

    private String toGateLevel(String measureLevelCode) {
        if (measureLevelCode == null || measureLevelCode.isBlank()) {
            return null;
        }
        return MeasureLevelCode.fromCode(measureLevelCode).getGateLevelName();
    }

    private String toMeasureStatusName(String measureStatusCode) {
        return ComMeasureStatusCode.fromCode(measureStatusCode).getName();
    }

    private NodeMeasureListResponse.SubmissionResponse toSubmissionResponse(String measureLevelCode, String measureStatusCode, MeasureSubmissionBriefDto dto) {
        if (MeasureLevelCode.isIl0OrIl1(measureLevelCode)) {
            return null;
        }
        if (ComMeasureStatusCode.COMPLETED.getCode().equals(measureStatusCode)
                || ComMeasureStatusCode.DROP.getCode().equals(measureStatusCode)) {
            return null;
        }
        NodeMeasureListResponse.SubmissionResponse response = new NodeMeasureListResponse.SubmissionResponse();
        if (dto == null) {
            response.setSubmissionStatus(NOT_SUBMITTED.getCode());
            return response;
        }
        response.setSubmissionStatus(SUBMITTED.getCode());
        response.setDate(dto.getSubmittedDate().toLocalDate());
        return response;
    }

    private NodeMeasureListResponse.TaskResponse toTaskResponse(MeasureTaskBriefDto dto) {
        NodeMeasureListResponse.TaskResponse response = new NodeMeasureListResponse.TaskResponse();
        response.setAction(dto.getAction());
        response.setStartDate(dto.getStartDate());
        response.setEndDate(dto.getEndDate());
        response.setDays(dto.getDays());
        return response;
    }

    private ComCodeResponse resolveDepartment(String code, String lang) {
        return comCodeQueryUseCase.getDepartmentByCode(code, lang);
    }

}
