package com.lge.winx.attachment.persistence.repository;

import com.lge.winx.attachment.persistence.entity.Attachment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttachmentJpaRepository extends JpaRepository<Attachment, Long> {

    Optional<Attachment> findByIdAndIsDeletedFalse(Long id);

    List<Attachment> findAllByRefTableIdAndAttachTypeCodeAndIsDeletedFalse(Long refTableId, String attachTypeCode);
}
