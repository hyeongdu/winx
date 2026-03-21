package com.lge.winx.biz.measure.task.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/**
 * Task trackingId 정책 검증.
 * <p>
 * <b>정책</b>: 하나의 집계 스코프(예: 한 {@code NodeMeasure})에 속한 Task 목록에서,
 * 비어 있지 않은 {@code trackingId}는 서로 중복되면 안 된다.
 * </p>
 * <p>
 * 대부분 {@link #findDuplicateTrackingIds(List, Function)} 또는
 * {@link #findDuplicateTrackingIds(List, ToIntFunction, Function)} 한 줄이면 된다.
 * {@link TaskTrackingEntry}를 직접 조립하는 건 Mass Upload처럼 특수한 경우만 쓰면 된다.
 * </p>
 */
public final class TaskValidator {

    private TaskValidator() {
    }

    /**
     * 정책 위반: 동일 스코프에서 trim 후 동일한 trackingId가 2건 이상이면, 해당 id마다 관련 {@code ref} 전부를 반환한다.
     * <p>
     * {@code null}·공백 trackingId는 정책 대상에서 제외한다.
     * </p>
     *
     * @return 중복이 난 trackingId(trim) → 그 id가 붙은 ref 목록(2개 이상). 위반 없으면 빈 맵
     */
    public static Map<String, List<Integer>> findDuplicateTrackingIds(List<TaskTrackingEntry> entries) {
        Map<String, List<Integer>> byTrimmedId = new LinkedHashMap<>();
        for (TaskTrackingEntry e : entries) {
            if (e.trackingId() == null || e.trackingId().isBlank()) {
                continue;
            }
            String tid = e.trackingId().trim();
            byTrimmedId.computeIfAbsent(tid, k -> new ArrayList<>()).add(e.ref());
        }
        Map<String, List<Integer>> duplicates = new LinkedHashMap<>();
        for (Map.Entry<String, List<Integer>> e : byTrimmedId.entrySet()) {
            if (e.getValue().size() > 1) {
                duplicates.put(e.getKey(), e.getValue());
            }
        }
        return duplicates;
    }

    /**
     * 요소 목록 + trackingId 추출만 넘기면 된다. {@code ref}는 <b>리스트 인덱스(0부터)</b>로 고정된다.
     * <p>
     * 예: {@code findDuplicateTrackingIds(request.getTaskPlanList(), TaskPlanItemRequest::getTrackingIdString)}
     * </p>
     * <p>
     * 이미 {@link TaskTrackingEntry}에 원하는 {@code ref}가 들어 있다면
     * {@code findDuplicateTrackingIds(List&lt;TaskTrackingEntry&gt;)} 오버로드를 쓴다.
     * </p>
     */
    public static <T> Map<String, List<Integer>> findDuplicateTrackingIds(
            List<T> items,
            Function<T, String> trackingIdExtractor) {
        if (items == null || items.isEmpty()) {
            return Map.of();
        }
        List<TaskTrackingEntry> entries = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            entries.add(new TaskTrackingEntry(i, trackingIdExtractor.apply(items.get(i))));
        }
        return findDuplicateTrackingIds(entries);
    }

    /**
     * {@code ref}를 인덱스가 아닌 값(엑셀 행 번호, PK 등)으로 두고 싶을 때.
     * <p>
     * 예: {@code findDuplicateTrackingIds(rows, TaskUploadRowDto::getRowNumber, r -> cellTask(r, TASK_TRACKING_ID))}
     * </p>
     */
    public static <T> Map<String, List<Integer>> findDuplicateTrackingIds(
            List<T> items,
            ToIntFunction<T> refExtractor,
            Function<T, String> trackingIdExtractor) {
        if (items == null || items.isEmpty()) {
            return Map.of();
        }
        List<TaskTrackingEntry> entries = new ArrayList<>(items.size());
        for (T item : items) {
            entries.add(new TaskTrackingEntry(refExtractor.applyAsInt(item), trackingIdExtractor.apply(item)));
        }
        return findDuplicateTrackingIds(entries);
    }

    /**
     * {@link String} 리스트만 있을 때. {@link #findDuplicateTrackingIds(List, Function)} 와 동일하게 ref는 인덱스다.
     */
    public static Map<String, List<Integer>> findDuplicateTrackingIdsByListOrder(List<String> trackingIdsInOrder) {
        if (trackingIdsInOrder == null || trackingIdsInOrder.isEmpty()) {
            return Map.of();
        }
        return findDuplicateTrackingIds(trackingIdsInOrder, Function.identity());
    }

    /**
     * 한 Task 후보: 정책 검증 시 오류 메시지에 쓸 {@code ref}와 필드에서 읽은 trackingId 원문.
     */
    public record TaskTrackingEntry(int ref, String trackingId) {
    }
}
