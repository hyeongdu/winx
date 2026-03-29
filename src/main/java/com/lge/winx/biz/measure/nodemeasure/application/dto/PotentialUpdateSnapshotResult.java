package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PotentialUpdateSnapshotResult {
    private final Long measureId;
    private final Map<Long, MeasurePotential> oldPotentialById;
    private final Map<Long, MeasurePotential> newPotentialById;
    private final Map<Long, List<MeasurePotentialDetail>> oldDetailsByPotentialId;
    private final Map<Long, List<MeasurePotentialDetail>> newDetailsByPotentialId;
    @Builder.Default
    private final boolean currencyChanged = false;

    /**
     * 저장 전·후 활성 potential/detail 스냅샷에 실질적인 차이가 있으면 true.
     * 변경이 없으면 potential 히스토리를 남기지 않기 위한 판별에 사용한다.
     */
    public boolean hasPotentialOrDetailChanges() {
        if (currencyChanged) {
            return true;
        }
        Map<Long, MeasurePotential> oldP = oldPotentialById != null ? oldPotentialById : Map.of();
        Map<Long, MeasurePotential> newP = newPotentialById != null ? newPotentialById : Map.of();
        Map<Long, List<MeasurePotentialDetail>> oldD =
                oldDetailsByPotentialId != null ? oldDetailsByPotentialId : Map.of();
        Map<Long, List<MeasurePotentialDetail>> newD =
                newDetailsByPotentialId != null ? newDetailsByPotentialId : Map.of();

        for (Long id : oldP.keySet()) {
            if (!newP.containsKey(id)) {
                return true;
            }
        }
        for (Long id : newP.keySet()) {
            if (!oldP.containsKey(id)) {
                return true;
            }
            MeasurePotential o = oldP.get(id);
            MeasurePotential n = newP.get(id);
            if (isPotentialHeaderChanged(o, n)) {
                return true;
            }
            if (isDetailListChanged(oldD.getOrDefault(id, List.of()), newD.getOrDefault(id, List.of()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPotentialHeaderChanged(MeasurePotential o, MeasurePotential n) {
        if (o == null || n == null) {
            return o != n;
        }
        return !Objects.equals(o.getMeasureAccountCode(), n.getMeasureAccountCode())
                || !Objects.equals(o.getMeasureAccountName(), n.getMeasureAccountName());
    }

    private static boolean isDetailListChanged(
            List<MeasurePotentialDetail> oldList, List<MeasurePotentialDetail> newList) {
        Map<Long, MeasurePotentialDetail> oldMap = toDetailByIdMap(oldList);
        Map<Long, MeasurePotentialDetail> newMap = toDetailByIdMap(newList);
        if (!oldMap.keySet().equals(newMap.keySet())) {
            return true;
        }
        for (Long detailId : oldMap.keySet()) {
            if (isDetailChanged(oldMap.get(detailId), newMap.get(detailId))) {
                return true;
            }
        }
        return false;
    }

    private static Map<Long, MeasurePotentialDetail> toDetailByIdMap(List<MeasurePotentialDetail> details) {
        Map<Long, MeasurePotentialDetail> map = new LinkedHashMap<>();
        if (details == null) {
            return map;
        }
        for (MeasurePotentialDetail d : details) {
            if (d.getId() != null) {
                map.put(d.getId(), d);
            }
        }
        return map;
    }

    private static boolean isDetailChanged(MeasurePotentialDetail a, MeasurePotentialDetail b) {
        if (a == null || b == null) {
            return a != b;
        }
        return !Objects.equals(a.getYear(), b.getYear())
                || amountChanged(a.getAmountJan(), b.getAmountJan())
                || amountChanged(a.getAmountFeb(), b.getAmountFeb())
                || amountChanged(a.getAmountMar(), b.getAmountMar())
                || amountChanged(a.getAmountApr(), b.getAmountApr())
                || amountChanged(a.getAmountMay(), b.getAmountMay())
                || amountChanged(a.getAmountJun(), b.getAmountJun())
                || amountChanged(a.getAmountJul(), b.getAmountJul())
                || amountChanged(a.getAmountAug(), b.getAmountAug())
                || amountChanged(a.getAmountSep(), b.getAmountSep())
                || amountChanged(a.getAmountOct(), b.getAmountOct())
                || amountChanged(a.getAmountNov(), b.getAmountNov())
                || amountChanged(a.getAmountDec(), b.getAmountDec())
                || amountChanged(a.getTotalAmount(), b.getTotalAmount());
    }

    private static boolean amountChanged(BigDecimal x, BigDecimal y) {
        if (x == null && y == null) {
            return false;
        }
        if (x == null || y == null) {
            return true;
        }
        return x.compareTo(y) != 0;
    }
}

