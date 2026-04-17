package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureOwnerTransferRequestQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferRequestItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureOwnerTransferRequestItemUseCase;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 이관 신청 단건 조회. approval 모듈에서 권한이관(02)·승인요청(00)·활성 Measure 조건으로 조회한 뒤,
 * 사용자·직책명을 보강해 API 응답으로 변환한다. 목록 API와 달리 PMO/Owner 역할로 조회 범위를 나누지 않는다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureOwnerTransferRequestItemService implements MeasureOwnerTransferRequestItemUseCase {

    private final UserQueryPort userQueryPort;
    private final MeasureOwnerTransferRequestQueryUseCase measureOwnerTransferRequestQueryUseCase;
    private final ComCodeQueryUseCase comCodeQueryUseCase;

    /**
     * {@code measure_approval.id}와 사업 ID로 이관 신청 한 건을 조회한다.
     *
     * @param nodeBusinessId 클라이언트가 넘긴 사업 ID. DB에 저장된 Measure의 사업과 다르면 {@code APPROVAL_NOT_FOUND}
     * @param approvalId 승인 PK ({@code measure_approval.id})
     * @param lang 직책명 등 공통코드 언어. 비어 있으면 {@code ko}
     * @return 이관 신청 한 건 응답 (Owner·toOwner 이름·직책 포함)
     */
    @Override
    public MeasureOwnerTransferRequestItemResponse getByApprovalId(Long nodeBusinessId, Long approvalId, String lang) {
        OwnerTransferRequestItemDto dto = measureOwnerTransferRequestQueryUseCase.getRequestByApprovalId(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));

        if (!Objects.equals(nodeBusinessId, dto.getNodeBusinessId())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND);
        }

        String resolvedLang = (lang != null && !lang.isBlank()) ? lang : "ko";
        Map<String, String> positionCodeToName = comCodeQueryUseCase.getPositions(resolvedLang).stream()
                .collect(Collectors.toMap(p -> p.getCode(), p -> p.getName(), (a, b) -> a));

        Set<Long> userIds = Stream.of(dto.getMeasureOwnerId(), dto.getToOwnerId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));

        return MeasureOwnerTransferRequestItemMapping.toResponse(dto, userMap, positionCodeToName);
    }
}
