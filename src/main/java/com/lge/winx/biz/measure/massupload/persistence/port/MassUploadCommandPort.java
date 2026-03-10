package com.lge.winx.biz.measure.massupload.persistence.port;

import com.lge.winx.biz.measure.massupload.persistence.entity.MassUpload;

/** Mass Upload 이력 저장 Port. */
public interface MassUploadCommandPort {

    MassUpload save(MassUpload entity);
}
