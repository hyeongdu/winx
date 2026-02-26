package com.lge.winx.biz.measure.submission.persistence.adapter;

import com.lge.winx.biz.measure.submission.persistence.port.MySubmissionMeasureQueryPort;
import com.lge.winx.biz.measure.submission.persistence.repository.MySubmissionMeasureQuerydslRepository;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MySubmissionMeasureQueryAdapter implements MySubmissionMeasureQueryPort {

    private final MySubmissionMeasureQuerydslRepository repository;

    @Override
    public Set<Long> findSubmittedMeasureIds(List<Long> measureIds) {
        return repository.findSubmittedMeasureIds(measureIds);
    }
}
