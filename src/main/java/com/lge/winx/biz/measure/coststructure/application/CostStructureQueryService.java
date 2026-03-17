package com.lge.winx.biz.measure.coststructure.application;

import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.DisplayType;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountRowResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureItemResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureTotalResponse;
import com.lge.winx.biz.measure.coststructure.application.port.CostStructureQueryUseCase;
import com.lge.winx.biz.measure.coststructure.persistence.repository.CostStructureQuerydslRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CostStructureQueryService implements CostStructureQueryUseCase {

    private final CostStructureQuerydslRepository costStructureQuerydslRepository;
    private final InitiativeContextQueryPort initiativeContextQueryPort;

    @Override
    public CostStructureResponse getCostStructure(CostStructureSearchRequest request) {
        List<Long> initiativeIds = initiativeContextQueryPort.findInitiativeIdsByNode(
                request.getBusinessId(),
                request.getModuleId(),
                request.getWorkstreamId(),
                request.getProjectId(),
                request.getInitiativeId());

        if (initiativeIds != null && initiativeIds.isEmpty()) {
            return CostStructureResponse.builder().total(null).rows(List.of()).build();
        }

        DisplayType effectiveDisplayType = request.getDisplayType() != null ? request.getDisplayType() : DisplayType.PLAN;
        List<CostStructureAccountRowResponse> rows = resolveRows(request, initiativeIds);
        CostStructureTotalResponse total = calcTotal(rows, effectiveDisplayType);

        return CostStructureResponse.builder()
                .total(total)
                .rows(rows)
                .build();
    }

    // ── 전체 합계 계산 ───────────────────────────────────────────────────

    private CostStructureTotalResponse calcTotal(List<CostStructureAccountRowResponse> rows, DisplayType displayType) {
        List<CostStructureItemResponse> items = rows.stream()
                .flatMap(row -> row.getItems().stream())
                .toList();

        if (displayType == DisplayType.BOTH) {
            return CostStructureTotalResponse.builder()
                    .totalAmountPlan(sum(items, CostStructureItemResponse::getTotalAmountPlan))
                    .totalAmountActfc(sum(items, CostStructureItemResponse::getTotalAmountActfc))
                    .amountJanPlan(sum(items, CostStructureItemResponse::getAmountJanPlan))
                    .amountJanActfc(sum(items, CostStructureItemResponse::getAmountJanActfc))
                    .amountFebPlan(sum(items, CostStructureItemResponse::getAmountFebPlan))
                    .amountFebActfc(sum(items, CostStructureItemResponse::getAmountFebActfc))
                    .amountMarPlan(sum(items, CostStructureItemResponse::getAmountMarPlan))
                    .amountMarActfc(sum(items, CostStructureItemResponse::getAmountMarActfc))
                    .amountAprPlan(sum(items, CostStructureItemResponse::getAmountAprPlan))
                    .amountAprActfc(sum(items, CostStructureItemResponse::getAmountAprActfc))
                    .amountMayPlan(sum(items, CostStructureItemResponse::getAmountMayPlan))
                    .amountMayActfc(sum(items, CostStructureItemResponse::getAmountMayActfc))
                    .amountJunPlan(sum(items, CostStructureItemResponse::getAmountJunPlan))
                    .amountJunActfc(sum(items, CostStructureItemResponse::getAmountJunActfc))
                    .amountJulPlan(sum(items, CostStructureItemResponse::getAmountJulPlan))
                    .amountJulActfc(sum(items, CostStructureItemResponse::getAmountJulActfc))
                    .amountAugPlan(sum(items, CostStructureItemResponse::getAmountAugPlan))
                    .amountAugActfc(sum(items, CostStructureItemResponse::getAmountAugActfc))
                    .amountSepPlan(sum(items, CostStructureItemResponse::getAmountSepPlan))
                    .amountSepActfc(sum(items, CostStructureItemResponse::getAmountSepActfc))
                    .amountOctPlan(sum(items, CostStructureItemResponse::getAmountOctPlan))
                    .amountOctActfc(sum(items, CostStructureItemResponse::getAmountOctActfc))
                    .amountNovPlan(sum(items, CostStructureItemResponse::getAmountNovPlan))
                    .amountNovActfc(sum(items, CostStructureItemResponse::getAmountNovActfc))
                    .amountDecPlan(sum(items, CostStructureItemResponse::getAmountDecPlan))
                    .amountDecActfc(sum(items, CostStructureItemResponse::getAmountDecActfc))
                    .build();
        }

        return CostStructureTotalResponse.builder()
                .totalAmount(sum(items, CostStructureItemResponse::getTotalAmount))
                .amountJan(sum(items, CostStructureItemResponse::getAmountJan))
                .amountFeb(sum(items, CostStructureItemResponse::getAmountFeb))
                .amountMar(sum(items, CostStructureItemResponse::getAmountMar))
                .amountApr(sum(items, CostStructureItemResponse::getAmountApr))
                .amountMay(sum(items, CostStructureItemResponse::getAmountMay))
                .amountJun(sum(items, CostStructureItemResponse::getAmountJun))
                .amountJul(sum(items, CostStructureItemResponse::getAmountJul))
                .amountAug(sum(items, CostStructureItemResponse::getAmountAug))
                .amountSep(sum(items, CostStructureItemResponse::getAmountSep))
                .amountOct(sum(items, CostStructureItemResponse::getAmountOct))
                .amountNov(sum(items, CostStructureItemResponse::getAmountNov))
                .amountDec(sum(items, CostStructureItemResponse::getAmountDec))
                .build();
    }

    // ── 헬퍼 ────────────────────────────────────────────────────────────

    private BigDecimal sum(List<CostStructureItemResponse> items,
            Function<CostStructureItemResponse, BigDecimal> getter) {
        return items.stream()
                .map(getter)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<CostStructureAccountRowResponse> resolveRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        DisplayType displayType = request.getDisplayType();
        if (displayType == null) {
            displayType = DisplayType.PLAN;
        }
        return switch (displayType) {
            case PLAN -> costStructureQuerydslRepository.findPlanRows(request, initiativeIds);
            case ACTFC -> costStructureQuerydslRepository.findActFcRows(request, initiativeIds);
            case BOTH -> costStructureQuerydslRepository.findBothRows(request, initiativeIds);
        };
    }
}
