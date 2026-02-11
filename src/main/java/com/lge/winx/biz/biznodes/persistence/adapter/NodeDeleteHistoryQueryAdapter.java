package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteHistoryQueryPort;
import com.lge.winx.biz.biznodes.persistence.query.NodeDeleteHistoryQuerydslRepository;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistoryHeadDto;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NodeDeleteHistoryQueryAdapter implements NodeDeleteHistoryQueryPort {

    private final NodeDeleteHistoryQuerydslRepository nodeDeleteHistoryQuerydslRepository;

    @Override
    public Page<NodeDeleteHistoryHeadDto> findTopDetailPage(Long businessId, String keyword,
            LocalDateTime start, LocalDateTime end, Pageable pageable) {
        return nodeDeleteHistoryQuerydslRepository.findTopDetailPage(businessId, keyword, start, end, pageable);
    }
}
