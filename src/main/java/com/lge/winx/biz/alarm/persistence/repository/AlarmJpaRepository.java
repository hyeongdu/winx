package com.lge.winx.biz.alarm.persistence.repository;

import com.lge.winx.biz.alarm.persistence.entity.Alarm;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AlarmJpaRepository extends JpaRepository<Alarm, Long> {

    long countByReceiverIdAndNodeBusinessIdAndIsReadFalse(String receiverId, Long nodeBusinessId);

    Page<Alarm> findByReceiverIdAndNodeBusinessIdAndIsReadFalseOrderByRegDtmDesc(
            String receiverId, Long nodeBusinessId, Pageable pageable);

    Optional<Alarm> findByIdAndReceiverId(Long id, String receiverId);

    @Modifying
    @Query("UPDATE Alarm a SET a.isRead = true, a.readDtm = :readDtm WHERE a.receiverId = :receiverId AND a.nodeBusinessId = :nodeBusinessId")
    int markAllAsReadByReceiverIdAndNodeBusinessId(
            @Param("receiverId") String receiverId,
            @Param("nodeBusinessId") Long nodeBusinessId,
            @Param("readDtm") LocalDateTime readDtm);
}
