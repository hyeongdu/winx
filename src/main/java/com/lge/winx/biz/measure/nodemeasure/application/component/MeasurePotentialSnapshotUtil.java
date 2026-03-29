package com.lge.winx.biz.measure.nodemeasure.application.component;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Potential 저장 전·후 스냅샷은 동일 영속 엔티티를 가리키면 갱신 후 값이 섞이므로, 비교용으로 얕은 복사본을 담는다.
 * <p>실행 저장, Mass Upload, Plan 스냅샷 갱신 등 서로 다른 진입점에서 동일 규칙으로 공유한다.</p>
 */
public final class MeasurePotentialSnapshotUtil {

    private MeasurePotentialSnapshotUtil() {}

    public static Map<Long, MeasurePotential> mapPotentialById(List<MeasurePotential> potentials) {
        Map<Long, MeasurePotential> map = new LinkedHashMap<>();
        if (potentials == null) {
            return map;
        }
        for (MeasurePotential p : potentials) {
            if (p != null && p.getId() != null) {
                map.put(p.getId(), shallowCopyPotential(p));
            }
        }
        return map;
    }

    /**
     * 조회된 detail 행을 shallow copy 후 {@code measure_potential_id}로 묶는다.
     * (해당 id를 가진 행이 없으면 맵에 키가 생기지 않는다 — 기존 실행 저장·Mass Upload 동작과 동일.)
     */
    public static Map<Long, List<MeasurePotentialDetail>> detailsGroupedByPotentialId(
            List<MeasurePotentialDetail> details) {
        if (details == null || details.isEmpty()) {
            return Map.of();
        }
        return details.stream()
                .map(MeasurePotentialSnapshotUtil::shallowCopyDetail)
                .collect(Collectors.groupingBy(MeasurePotentialDetail::getMeasurePotentialId, LinkedHashMap::new,
                        Collectors.toList()));
    }

    /**
     * {@code everyPotentialId}의 각 id에 대해 리스트를 만들고, 조회된 detail을 해당 potentialId 버킷에 shallow copy로 담는다.
     * detail이 없는 potential은 빈 리스트로 남긴다.
     */
    public static Map<Long, List<MeasurePotentialDetail>> detailsGroupedByPotentialId(
            Collection<Long> everyPotentialId,
            List<MeasurePotentialDetail> details) {
        Map<Long, List<MeasurePotentialDetail>> map = new LinkedHashMap<>();
        if (everyPotentialId != null) {
            for (Long id : everyPotentialId) {
                if (id != null) {
                    map.put(id, new ArrayList<>());
                }
            }
        }
        if (details != null) {
            for (MeasurePotentialDetail d : details) {
                if (d.getMeasurePotentialId() == null) {
                    continue;
                }
                List<MeasurePotentialDetail> bucket = map.get(d.getMeasurePotentialId());
                if (bucket != null) {
                    bucket.add(shallowCopyDetail(d));
                }
            }
        }
        return map;
    }

    public static MeasurePotential shallowCopyPotential(MeasurePotential src) {
        if (src == null) {
            return null;
        }
        MeasurePotential p = new MeasurePotential();
        p.setId(src.getId());
        p.setNodeMeasureId(src.getNodeMeasureId());
        p.setMeasureAccountCode(src.getMeasureAccountCode());
        p.setMeasureAccountName(src.getMeasureAccountName());
        p.setTrackingId(src.getTrackingId());
        p.setIsActive(src.getIsActive());
        p.setRegId(src.getRegId());
        p.setRegDtm(src.getRegDtm());
        p.setUpdId(src.getUpdId());
        p.setUpdDtm(src.getUpdDtm());
        return p;
    }

    public static MeasurePotentialDetail shallowCopyDetail(MeasurePotentialDetail src) {
        if (src == null) {
            return null;
        }
        MeasurePotentialDetail d = new MeasurePotentialDetail();
        d.setId(src.getId());
        d.setMeasurePotentialId(src.getMeasurePotentialId());
        d.setYear(src.getYear());
        d.setAmountJan(src.getAmountJan());
        d.setAmountFeb(src.getAmountFeb());
        d.setAmountMar(src.getAmountMar());
        d.setAmountApr(src.getAmountApr());
        d.setAmountMay(src.getAmountMay());
        d.setAmountJun(src.getAmountJun());
        d.setAmountJul(src.getAmountJul());
        d.setAmountAug(src.getAmountAug());
        d.setAmountSep(src.getAmountSep());
        d.setAmountOct(src.getAmountOct());
        d.setAmountNov(src.getAmountNov());
        d.setAmountDec(src.getAmountDec());
        d.setTotalAmount(src.getTotalAmount());
        d.setRegId(src.getRegId());
        d.setRegDtm(src.getRegDtm());
        d.setUpdId(src.getUpdId());
        d.setUpdDtm(src.getUpdDtm());
        return d;
    }
}
