package com.lge.winx.biz.measure.shared.persistence.mapper;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSecurityUser;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** {@link MeasureSecurityUser} 신규 행 적재용 매핑. */
public final class MeasureSecurityUserMapper {

    private MeasureSecurityUserMapper() {
    }

    /**
     * 한 Measure에 대해 reader ID마다 신규 열람 권한 행을 만든다. {@code regId}/{@code regDtm}은 등록 메타로
     * 동일하게 채운다.
     */
    public static List<MeasureSecurityUser> toNewRows(
            Long nodeMeasureId, List<Long> readerIds, String regId, LocalDateTime regDtm) {
        List<Long> uniqueReaderIds =
                readerIds.stream().filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new)).stream()
                        .toList();
        List<MeasureSecurityUser> rows = new ArrayList<>(uniqueReaderIds.size());
        for (Long readerId : uniqueReaderIds) {
            MeasureSecurityUser row = new MeasureSecurityUser();
            row.setNodeMeasureId(nodeMeasureId);
            row.setReaderId(readerId);
            row.setRegId(regId);
            row.setRegDtm(regDtm);
            rows.add(row);
        }
        return rows;
    }
}
