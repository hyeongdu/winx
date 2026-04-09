package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureOwnerTransferRequestQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferRequestItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureOwnerTransferRequestListUseCase;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 이관 신청 요청 중 목록 조회 (페이지네이션 없음).
 * <p>
 * 권한: PMO/ADMIN은 해당 사업의 isActive=TRUE인 Measure 중 권한이관 승인 요청(REQUEST) 상태인 건 전체 조회,
 * 그 외 역할은 요청자(contextUser)가 measureOwnerId인 Measure만 조회.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureOwnerTransferRequestListService implements MeasureOwnerTransferRequestListUseCase {

    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final UserQueryPort userQueryPort;
    private final MeasureOwnerTransferRequestQueryUseCase measureOwnerTransferRequestQueryUseCase;
    private final ComCodeQueryUseCase comCodeQueryUseCase;

    /**
     * 사업 기준으로 이관 신청 요청 중인 Measure 목록을 반환한다.
     * 권한에 따라 전체 또는 본인 소유 Measure만 조회 후, Owner 이름을 보강하여 응답 DTO로 매핑한다.
     *
     * @param nodeBusinessId 사업 ID (필수)
     * @return approvalId, measureId, measureTrackingId, measureName, owner/toOwner 정보, requestDate 목록
     */
    @Override
    public List<MeasureOwnerTransferRequestItemResponse> getRequestList(Long nodeBusinessId, String lang) {
        // 요청자 ID 및 해당 사업에서의 권한에 따른 조회 범위 결정
        Long contextUserId = ContextInfoUtil.getContextMemberNoToLong();
        boolean restrictToContextUser = resolveRestrictToContextUser(contextUserId, nodeBusinessId);
        Long measureOwnerIdFilter = restrictToContextUser ? contextUserId : null;
        log.info("[OwnerTransferRequest] nodeBusinessId={}, contextUserId={}, restrictToContextUser={}, measureOwnerIdFilter={}",
                nodeBusinessId, contextUserId, restrictToContextUser, measureOwnerIdFilter);

        // 권한이관 승인 요청(REQUEST) 상태인 건만 approval 쪽에서 조회
        List<OwnerTransferRequestItemDto> list = measureOwnerTransferRequestQueryUseCase.getRequestList(
                nodeBusinessId, measureOwnerIdFilter);
        log.info("[OwnerTransferRequest] query result size={}, items={}", list.size(), list);

        if (list.isEmpty()) {
            return List.of();
        }

        // 목록에 등장한 measureOwnerId + toOwnerId 모두 일괄 조회
        Set<Long> userIds = list.stream()
                .flatMap(dto -> Stream.of(dto.getMeasureOwnerId(), dto.getToOwnerId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));

        // 직책 코드 → 직책 명 매핑
        String resolvedLang = (lang != null && !lang.isBlank()) ? lang : "ko";
        Map<String, String> positionCodeToName = comCodeQueryUseCase.getPositions(resolvedLang).stream()
                .collect(Collectors.toMap(p -> p.getCode(), p -> p.getName(), (a, b) -> a));

        return list.stream()
                .map(dto -> toResponse(dto, userMap, positionCodeToName))
                .toList();
    }

    /**
     * 요청자가 해당 사업에서 PMO/ADMIN이면 false(전체 조회), 아니면 true(본인 Measure만 조회).
     * 사업 소속·역할이 없으면 APPROVAL_BUSINESS_ACCESS_DENIED 예외.
     */
    private boolean resolveRestrictToContextUser(Long contextUserId, Long nodeBusinessId) {
        Role role = userBusinessRoleResolver.findRole(contextUserId, nodeBusinessId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_BUSINESS_ACCESS_DENIED));
        return role != Role.PMO && role != Role.ADMIN;
    }

    /**
     * approval에서 조회한 DTO에 Owner 이름·직책, toOwner 이름·직책을 채워 API 응답 DTO로 변환한다.
     */
    private static MeasureOwnerTransferRequestItemResponse toResponse(
            OwnerTransferRequestItemDto dto, Map<Long, User> userMap, Map<String, String> positionCodeToName) {
        MeasureOwnerTransferRequestItemResponse res = new MeasureOwnerTransferRequestItemResponse();
        res.setApprovalId(dto.getApprovalId());
        res.setMeasureId(dto.getMeasureId());
        res.setMeasureTrackingId(dto.getMeasureTrackingId());
        res.setMeasureName(dto.getMeasureName());

        User owner = dto.getMeasureOwnerId() != null ? userMap.get(dto.getMeasureOwnerId()) : null;
        res.setMeasureOwnerId(dto.getMeasureOwnerId());
        if (owner != null) {
            res.setMeasureOwnerName(owner.getName());
            res.setMeasureOwnerPositionCode(owner.getPositionCode());
            res.setMeasureOwnerPositionName(owner.getPositionCode() != null
                    ? positionCodeToName.get(owner.getPositionCode()) : null);
        }

        User toOwner = dto.getToOwnerId() != null ? userMap.get(dto.getToOwnerId()) : null;
        res.setToOwnerId(dto.getToOwnerId());
        if (toOwner != null) {
            res.setToOwnerName(toOwner.getName());
            res.setToOwnerPositionCode(toOwner.getPositionCode());
            res.setToOwnerPositionName(toOwner.getPositionCode() != null
                    ? positionCodeToName.get(toOwner.getPositionCode()) : null);
        }

        res.setRequestDate(dto.getRequestDate());
        return res;
    }
}
