package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureOwnerTransferRequestQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferRequestItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureOwnerTransferRequestListUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 이관 신청 요청 중 목록 조회 (페이지네이션 없음).
 * <p>
 * 권한: PMO/ADMIN은 해당 사업의 isActive=TRUE인 Measure 중 권한이관 승인 요청(REQUEST) 상태인 건 전체 조회,
 * 그 외 역할은 요청자(contextUser)가 measureOwnerId인 Measure만 조회.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureOwnerTransferRequestListService implements MeasureOwnerTransferRequestListUseCase {

    private final UserBusinessQueryPort userBusinessQueryPort;
    private final UserQueryPort userQueryPort;
    private final MeasureOwnerTransferRequestQueryUseCase measureOwnerTransferRequestQueryUseCase;

    /**
     * 사업 기준으로 이관 신청 요청 중인 Measure 목록을 반환한다.
     * 권한에 따라 전체 또는 본인 소유 Measure만 조회 후, Owner 이름을 보강하여 응답 DTO로 매핑한다.
     *
     * @param nodeBusinessId 사업 ID (필수)
     * @return measureId, measureTrackingId, measureName, measureOwnerId, measureOwnerName, requestDate 목록
     */
    @Override
    public List<MeasureOwnerTransferRequestItemResponse> getRequestList(Long nodeBusinessId) {
        // 요청자 ID 및 해당 사업에서의 권한에 따른 조회 범위 결정
        Long contextUserId = ContextInfoUtil.getContextMemberNoToLong();
        boolean restrictToContextUser = resolveRestrictToContextUser(contextUserId, nodeBusinessId);
        Long measureOwnerIdFilter = restrictToContextUser ? contextUserId : null;

        // 권한이관 승인 요청(REQUEST) 상태인 건만 approval 쪽에서 조회
        List<OwnerTransferRequestItemDto> list = measureOwnerTransferRequestQueryUseCase.getRequestList(
                nodeBusinessId, measureOwnerIdFilter);

        if (list.isEmpty()) {
            return List.of();
        }

        // 목록에 등장한 measureOwnerId 기준으로 사용자 이름 일괄 조회
        List<Long> ownerIds = list.stream()
                .map(OwnerTransferRequestItemDto::getMeasureOwnerId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> ownerNameMap = userQueryPort.findAllById(ownerIds).stream()
                .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));

        return list.stream()
                .map(dto -> toResponse(dto, ownerNameMap))
                .toList();
    }

    /**
     * 요청자가 해당 사업에서 PMO/ADMIN이면 false(전체 조회), 아니면 true(본인 Measure만 조회).
     * 사업 소속·역할이 없으면 APPROVAL_BUSINESS_ACCESS_DENIED 예외.
     */
    private boolean resolveRestrictToContextUser(Long contextUserId, Long nodeBusinessId) {
        Optional<String> roleCodeOpt = userBusinessQueryPort.findRoleCode(contextUserId, nodeBusinessId);
        if (roleCodeOpt.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_BUSINESS_ACCESS_DENIED);
        }
        boolean isPmoOrAdmin = roleCodeOpt
                .filter(rc -> com.lge.winx.account.user.enums.Role.PMO.getCode().equals(rc)
                        || com.lge.winx.account.user.enums.Role.ADMIN.getCode().equals(rc))
                .isPresent();
        return !isPmoOrAdmin;
    }

    /**
     * approval에서 조회한 DTO에 Owner 이름을 채워 API 응답 DTO로 변환한다.
     */
    private static MeasureOwnerTransferRequestItemResponse toResponse(
            OwnerTransferRequestItemDto dto, Map<Long, String> ownerNameMap) {
        MeasureOwnerTransferRequestItemResponse res = new MeasureOwnerTransferRequestItemResponse();
        res.setMeasureId(dto.getMeasureId());
        res.setMeasureTrackingId(dto.getMeasureTrackingId());
        res.setMeasureName(dto.getMeasureName());
        res.setMeasureOwnerId(dto.getMeasureOwnerId());
        res.setMeasureOwnerName(dto.getMeasureOwnerId() != null ? ownerNameMap.get(dto.getMeasureOwnerId()) : null);
        res.setRequestDate(dto.getRequestDate());
        return res;
    }
}
