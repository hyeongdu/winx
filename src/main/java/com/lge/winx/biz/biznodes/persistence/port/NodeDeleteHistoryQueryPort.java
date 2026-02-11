package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistoryHeadDto;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NodeDeleteHistoryQueryPort {
    Page<NodeDeleteHistoryHeadDto> findTopDetailPage(Long businessId, String keyword,
            LocalDateTime start, LocalDateTime end, Pageable pageable);
}
