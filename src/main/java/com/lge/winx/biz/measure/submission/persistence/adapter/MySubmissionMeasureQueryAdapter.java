package com.lge.winx.biz.measure.submission.persistence.adapter;

import com.lge.winx.biz.measure.submission.persistence.dto.MySubmissionMeasureDto;
import com.lge.winx.biz.measure.submission.persistence.port.MySubmissionMeasureQueryPort;
import com.lge.winx.biz.measure.submission.persistence.repository.MySubmissionMeasureQuerydslRepository;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MySubmissionMeasureQueryAdapter implements MySubmissionMeasureQueryPort {

    private final MySubmissionMeasureQuerydslRepository repository;

    @Override
    public Set<Long> findSubmittedMeasureIds(List<Long> measureIds) {
        return repository.findSubmittedMeasureIds(measureIds);
    }

    @Override
    public Page<MySubmissionMeasureDto> findPageByOwnerAndBusinessOrderBySubmission(
            Long ownerId, Long businessId, String statusCode, List<String> levelCodes,
            String search, int year, int month, Integer yearFilter, String sort, Pageable pageable) {
        return repository.findPageByOwnerAndBusinessOrderBySubmission(
                ownerId, businessId, statusCode, levelCodes, search, year, month, yearFilter, sort, pageable);
    }

    @Override
    public Page<MySubmissionMeasureDto> findPageByBusinessOrderBySubmission(
            Long businessId, String statusCode, List<String> levelCodes,
            String search, int year, int month, Integer yearFilter, String sort, Pageable pageable) {
        return repository.findPageByBusinessOrderBySubmission(
                businessId, statusCode, levelCodes, search, year, month, yearFilter, sort, pageable);
    }

    @Override
    public int findDefaultSortPageOf(Long measureId, String trackingId, Long ownerId, Long businessId,
            String statusCode, List<String> levelCodes, String search, int year, int month, Integer yearFilter, int pageSize) {
        return repository.findDefaultSortPageOf(
                measureId, trackingId, ownerId, businessId, statusCode, levelCodes, search, year, month, yearFilter, pageSize);
    }
}
