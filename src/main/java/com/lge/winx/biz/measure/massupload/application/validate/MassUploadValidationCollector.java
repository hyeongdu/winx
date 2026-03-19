package com.lge.winx.biz.measure.massupload.application.validate;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Validation 단계에서 applied/notApplied를 수집하는 전용 컬렉터.
 * <p>
 * - 응답 생성을 위해 List를 유지한다.
 * - 중복 추가 방지/빠른 조회를 위해 (sheet,row) 인덱스를 Set으로 함께 유지한다.
 * </p>
 */
final class MassUploadValidationCollector {

    private final List<MassUploadAppliedItemDto> appliedItems = new ArrayList<>();
    private final List<MassUploadNotAppliedItemDto> notAppliedItems = new ArrayList<>();

    private final Set<RowRef> notAppliedRowRefs = new HashSet<>();

    List<MassUploadAppliedItemDto> getAppliedItems() {
        return appliedItems;
    }

    List<MassUploadNotAppliedItemDto> getNotAppliedItems() {
        return notAppliedItems;
    }

    boolean isNotAppliedRow(String sheet, Integer row) {
        return notAppliedRowRefs.contains(new RowRef(sheet, row));
    }

    void addApplied(MassUploadAppliedItemDto item) {
        if (item != null) {
            appliedItems.add(item);
        }
    }

    void addNotApplied(MassUploadNotAppliedItemDto item) {
        if (item == null) {
            return;
        }
        notAppliedItems.add(item);
        notAppliedRowRefs.add(new RowRef(item.getSheet(), item.getRow()));
    }

    private record RowRef(String sheet, Integer row) {
        RowRef {
            // null-safe normalize for Set key stability
            sheet = sheet != null ? sheet : "";
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof RowRef other)) {
                return false;
            }
            return Objects.equals(sheet, other.sheet) && Objects.equals(row, other.row);
        }

        @Override
        public int hashCode() {
            return Objects.hash(sheet, row);
        }
    }
}

