package com.lge.winx.biz.archiving.persistence.adapter;

import com.lge.winx.biz.archiving.persistence.entity.Archiving;
import com.lge.winx.biz.archiving.persistence.port.ArchivingQueryPort;
import com.lge.winx.biz.archiving.persistence.repository.ArchivingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ArchivingQueryAdapter implements ArchivingQueryPort {

    private final ArchivingRepository archivingRepository;

    @Override
    public Page<Archiving> findArchivingList(Long nodeBusinessId, String keyword, String creator, Pageable pageable) {
        return archivingRepository.findByFilters(nodeBusinessId, keyword, creator, pageable);
    }

    @Override
    public Archiving findById(Long id) {
        return archivingRepository.findById(id).orElse(null);
    }
}
