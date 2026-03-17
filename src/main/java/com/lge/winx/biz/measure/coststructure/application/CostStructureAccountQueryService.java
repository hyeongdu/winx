package com.lge.winx.biz.measure.coststructure.application;

import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureAccountRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountResponse;
import com.lge.winx.biz.measure.coststructure.application.port.CostStructureAccountQueryUseCase;
import com.lge.winx.biz.measure.coststructure.persistence.repository.CostStructureQuerydslRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CostStructureAccountQueryService implements CostStructureAccountQueryUseCase {

    private final CostStructureQuerydslRepository costStructureQuerydslRepository;
    private final InitiativeContextQueryPort initiativeContextQueryPort;

    @Override
    public CostStructureAccountResponse getCostStructureByAccount(CostStructureAccountRequest request) {
        List<Long> initiativeIds = initiativeContextQueryPort.findInitiativeIdsByNode(
                request.getBusinessId(),
                request.getModuleId(),
                request.getWorkstreamId(),
                request.getProjectId(),
                request.getInitiativeId());

        if (initiativeIds != null && initiativeIds.isEmpty()) {
            return CostStructureAccountResponse.builder().totalCount(0L).items(List.of()).build();
        }

        return costStructureQuerydslRepository.findAccountItems(request, initiativeIds);
    }
}
