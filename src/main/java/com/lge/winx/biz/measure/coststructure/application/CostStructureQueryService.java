package com.lge.winx.biz.measure.coststructure.application;

import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.DisplayType;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.PeriodType;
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

    /** 전체 합계에서 제외할 계정 코드 (기타KPI) */
    private static final String EXCLUDED_ACCOUNT_CODE = "AC0000";

    private final CostStructureQuerydslRepository costStructureQuerydslRepository;

    @Override
    public CostStructureResponse getCostStructure(CostStructureSearchRequest request) {
        long totalElements = costStructureQuerydslRepository.countNodeMeasures(request);
        List<CostStructureAccountRowResponse> rows = resolveRows(request);

        // period에 따라 월별 → 분기별 변환
        boolean isQuarterly = PeriodType.QUARTERLY.equals(request.getPeriod());
        if (isQuarterly) {
            rows = rows.stream().map(this::toQuarterlyAccountRow).toList();
        }

        CostStructureTotalResponse total = calcTotal(rows, isQuarterly);

        return CostStructureResponse.builder()
                .totalElements(totalElements)
                .total(total)
                .rows(rows)
                .build();
    }

    // ── 분기별 변환 ──────────────────────────────────────────────────────

    /**
     * AccountRow의 월별 소계와 items를 분기별(Q1~Q4)로 변환한다.
     * 변환 후 Jan~Dec 필드는 null.
     */
    private CostStructureAccountRowResponse toQuarterlyAccountRow(CostStructureAccountRowResponse row) {
        List<CostStructureItemResponse> quarterlyItems = row.getItems().stream()
                .map(this::toQuarterlyItem)
                .toList();

        return CostStructureAccountRowResponse.builder()
                .accountCode(row.getAccountCode())
                .accountName(row.getAccountName())
                .totalAmount(row.getTotalAmount())
                // 월별 null
                .amountJan(null).amountFeb(null).amountMar(null).amountApr(null)
                .amountMay(null).amountJun(null).amountJul(null).amountAug(null)
                .amountSep(null).amountOct(null).amountNov(null).amountDec(null)
                // 분기별 집계
                .amountQ1(add(row.getAmountJan(), row.getAmountFeb(), row.getAmountMar()))
                .amountQ2(add(row.getAmountApr(), row.getAmountMay(), row.getAmountJun()))
                .amountQ3(add(row.getAmountJul(), row.getAmountAug(), row.getAmountSep()))
                .amountQ4(add(row.getAmountOct(), row.getAmountNov(), row.getAmountDec()))
                .items(quarterlyItems)
                .build();
    }

    /** Item의 월별 금액을 분기별로 변환한다. Jan~Dec는 null. */
    private CostStructureItemResponse toQuarterlyItem(CostStructureItemResponse item) {
        return CostStructureItemResponse.builder()
                .no(item.getNo())
                .measureId(item.getMeasureId())
                .currency(item.getCurrency())
                .unit(item.getUnit())
                .totalAmount(item.getTotalAmount())
                // 월별 null
                .amountJan(null).amountFeb(null).amountMar(null).amountApr(null)
                .amountMay(null).amountJun(null).amountJul(null).amountAug(null)
                .amountSep(null).amountOct(null).amountNov(null).amountDec(null)
                // 분기별: Q1=Jan+Feb+Mar, Q2=Apr+May+Jun, Q3=Jul+Aug+Sep, Q4=Oct+Nov+Dec
                .amountQ1(add(item.getAmountJan(), item.getAmountFeb(), item.getAmountMar()))
                .amountQ2(add(item.getAmountApr(), item.getAmountMay(), item.getAmountJun()))
                .amountQ3(add(item.getAmountJul(), item.getAmountAug(), item.getAmountSep()))
                .amountQ4(add(item.getAmountOct(), item.getAmountNov(), item.getAmountDec()))
                .build();
    }

    // ── 전체 합계 계산 ───────────────────────────────────────────────────

    /**
     * 기타(AC0000) 제외 후 월별 or 분기별 합산.
     */
    private CostStructureTotalResponse calcTotal(List<CostStructureAccountRowResponse> rows,
            boolean isQuarterly) {
        List<CostStructureItemResponse> includedItems = rows.stream()
                .filter(row -> !EXCLUDED_ACCOUNT_CODE.equals(row.getAccountCode()))
                .flatMap(row -> row.getItems().stream())
                .toList();

        if (isQuarterly) {
            return CostStructureTotalResponse.builder()
                    .totalAmount(sum(includedItems, CostStructureItemResponse::getTotalAmount))
                    .amountQ1(sum(includedItems, CostStructureItemResponse::getAmountQ1))
                    .amountQ2(sum(includedItems, CostStructureItemResponse::getAmountQ2))
                    .amountQ3(sum(includedItems, CostStructureItemResponse::getAmountQ3))
                    .amountQ4(sum(includedItems, CostStructureItemResponse::getAmountQ4))
                    .build();
        }

        return CostStructureTotalResponse.builder()
                .totalAmount(sum(includedItems, CostStructureItemResponse::getTotalAmount))
                .amountJan(sum(includedItems, CostStructureItemResponse::getAmountJan))
                .amountFeb(sum(includedItems, CostStructureItemResponse::getAmountFeb))
                .amountMar(sum(includedItems, CostStructureItemResponse::getAmountMar))
                .amountApr(sum(includedItems, CostStructureItemResponse::getAmountApr))
                .amountMay(sum(includedItems, CostStructureItemResponse::getAmountMay))
                .amountJun(sum(includedItems, CostStructureItemResponse::getAmountJun))
                .amountJul(sum(includedItems, CostStructureItemResponse::getAmountJul))
                .amountAug(sum(includedItems, CostStructureItemResponse::getAmountAug))
                .amountSep(sum(includedItems, CostStructureItemResponse::getAmountSep))
                .amountOct(sum(includedItems, CostStructureItemResponse::getAmountOct))
                .amountNov(sum(includedItems, CostStructureItemResponse::getAmountNov))
                .amountDec(sum(includedItems, CostStructureItemResponse::getAmountDec))
                .build();
    }

    // ── 헬퍼 ────────────────────────────────────────────────────────────

    private BigDecimal add(BigDecimal... values) {
        BigDecimal result = BigDecimal.ZERO;
        for (BigDecimal v : values) {
            if (v != null)
                result = result.add(v);
        }
        return result;
    }

    private BigDecimal sum(List<CostStructureItemResponse> items,
            Function<CostStructureItemResponse, BigDecimal> getter) {
        return items.stream()
                .map(getter)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<CostStructureAccountRowResponse> resolveRows(CostStructureSearchRequest request) {
        DisplayType displayType = request.getDisplayType();
        if (displayType == null) {
            displayType = DisplayType.PLAN;
        }
        return switch (displayType) {
            case PLAN -> costStructureQuerydslRepository.findPlanRows(request);
            case ACTFC -> costStructureQuerydslRepository.findActFcRows(request);
            case BOTH -> costStructureQuerydslRepository.findBothRows(request);
        };
    }
}
