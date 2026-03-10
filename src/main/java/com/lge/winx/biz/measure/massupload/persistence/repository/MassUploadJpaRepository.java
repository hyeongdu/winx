package com.lge.winx.biz.measure.massupload.persistence.repository;

import com.lge.winx.biz.measure.massupload.persistence.entity.MassUpload;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MassUploadJpaRepository extends JpaRepository<MassUpload, Long> {
}
