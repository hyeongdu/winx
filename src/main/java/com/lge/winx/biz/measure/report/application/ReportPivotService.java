package com.lge.winx.biz.measure.report.application;

import com.lge.winx.biz.measure.report.api.dto.ReportPivotResponse;
import com.lge.winx.biz.measure.report.api.dto.ReportPivotSaveRequest;
import com.lge.winx.biz.measure.report.application.port.ReportPivotUseCase;
import com.lge.winx.biz.measure.report.persistence.entity.ReportPivot;
import com.lge.winx.biz.measure.report.persistence.repository.ReportPivotRepository;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ReportPivotService implements ReportPivotUseCase {

    private final ReportPivotRepository reportPivotRepository;

    @Override
    public Long save(ReportPivotSaveRequest request) {
        String currentUser = ContextInfoUtil.getContextMemberNoToString();
        ReportPivot reportPivot = new ReportPivot();
        
        BeanUtils.copyProperties(request, reportPivot, "id", "regId", "regDtm");
        reportPivot.setRegId(currentUser);
        reportPivot.setRegDtm(LocalDateTime.now());
        reportPivot.setUpdId(currentUser);
        reportPivot.setUpdDtm(LocalDateTime.now());

        return reportPivotRepository.save(reportPivot).getId();
    }

    @Override
    public void update(Long id, ReportPivotSaveRequest request) {
        String currentUser = ContextInfoUtil.getContextMemberNoToString();
        ReportPivot reportPivot = reportPivotRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("즐겨찾기를 찾을 수 없습니다. (ID: " + id + ")"));

        BeanUtils.copyProperties(request, reportPivot, "id", "regId", "regDtm");
        reportPivot.setUpdId(currentUser);
        reportPivot.setUpdDtm(LocalDateTime.now());

        reportPivotRepository.save(reportPivot);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReportPivotResponse> getFavorites(Long nodeBusinessId) {
        return reportPivotRepository.findAllByNodeBusinessId(nodeBusinessId).stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ReportPivotResponse getFavorite(Long id) {
        ReportPivot reportPivot = reportPivotRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Favorite not found: " + id));
        return convertToResponse(reportPivot);
    }

    @Override
    public void delete(Long id) {
        reportPivotRepository.deleteById(id);
    }

    private ReportPivotResponse convertToResponse(ReportPivot reportPivot) {
        ReportPivotResponse response = new ReportPivotResponse();
        BeanUtils.copyProperties(reportPivot, response);
        return response;
    }
}
