package com.lge.winx.attachment.persistence.repository;

import com.lge.winx.attachment.persistence.entity.Attachment;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {

    Optional<Attachment> findByIdAndIsDeletedFalse(Long id);

    Optional<Attachment> findFirstByAttachTypeCodeAndRefIdAndIsDeletedFalseOrderByRegDtmDescIdDesc(
            String attachTypeCode, Long refId);

    List<Attachment> findByAttachTypeCodeAndRefIdAndIsDeletedFalseOrderByRegDtmDescIdDesc(
            String attachTypeCode, Long refId);

    List<Attachment> findByRefIdAndIsDeletedFalseOrderByRegDtmDescIdDesc(Long refId);

    @Query("""
            select distinct a.refId
            from Attachment a
            where a.attachTypeCode = :attachTypeCode
              and a.refId in :refIds
              and a.isDeleted = false
            """)
    List<Long> findActiveRefIdsByAttachTypeCodeAndRefIdIn(@Param("attachTypeCode") String attachTypeCode,
            @Param("refIds") Collection<Long> refIds);
}
