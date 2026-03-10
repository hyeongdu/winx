package com.lge.winx.biz.measure.massupload.persistence.adapter;

import com.lge.winx.biz.measure.massupload.persistence.entity.MassUpload;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadCommandPort;
import com.lge.winx.biz.measure.massupload.persistence.repository.MassUploadJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MassUploadCommandAdapter implements MassUploadCommandPort {

    private final MassUploadJpaRepository massUploadJpaRepository;

    @Override
    public MassUpload save(MassUpload entity) {
        return massUploadJpaRepository.save(entity);
    }
}
