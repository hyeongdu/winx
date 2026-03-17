package com.lge.winx.biz.archiving.persistence.port;

import com.lge.winx.biz.archiving.persistence.entity.Archiving;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ArchivingQueryPort {
    Page<Archiving> findArchivingList(Long nodeBusinessId, String keyword, String creator, Pageable pageable);
    Archiving findById(Long id);
}
