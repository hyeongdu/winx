package com.lge.winx.old.feature.notice.repository;

import com.lge.winx.old.domain.board.Notice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface NoticeRepository extends JpaRepository<Notice, Long> {
    // 페이징 지원 메서드
    Page<Notice> findAllByOrderByRegisteredDateDesc(Pageable pageable);

    Page<Notice> findByIsVisibleTrueOrderByRegisteredDateDesc(Pageable pageable);

    /**
     * 공지기간 내에 있고 노출 가능한 공지사항 조회 (페이징 지원)
     */
    @Query("SELECT n FROM Notice n WHERE n.isVisible = true " +
            "AND n.startDate <= :currentDate AND n.endDate >= :currentDate " +
            "ORDER BY n.registeredDate DESC")
    Page<Notice> findActiveVisibleNotices(@Param("currentDate") LocalDate currentDate, Pageable pageable);

    /**
     * 공지기간 내에 있고 노출 가능한 공지사항 조회 (사용자 권한에 따라 필터링)
     * viewTo가 NULL이면 전체 대상, 특정 권한이면 해당 권한 사용자만 조회
     */
    @Query("SELECT n FROM Notice n WHERE n.isVisible = true " +
            "AND n.startDate <= :currentDate AND n.endDate >= :currentDate " +
            "AND (n.viewTo IS NULL OR n.viewTo.permissionCode = :userPermissionCode) " +
            "ORDER BY n.registeredDate DESC")
    Page<Notice> findActiveVisibleNoticesByPermission(
            @Param("currentDate") LocalDate currentDate,
            @Param("userPermissionCode") Integer userPermissionCode,
            Pageable pageable);

    // 호환성을 위한 기존 메서드 (deprecated - 페이징 버전 사용 권장)
    @Deprecated
    List<Notice> findAllByOrderByRegisteredDateDesc();

    @Deprecated
    List<Notice> findByIsVisibleTrueOrderByRegisteredDateDesc();

    @Deprecated
    @Query("SELECT n FROM Notice n WHERE n.isVisible = true " +
            "AND n.startDate <= :currentDate AND n.endDate >= :currentDate " +
            "ORDER BY n.registeredDate DESC")
    List<Notice> findActiveVisibleNotices(@Param("currentDate") LocalDate currentDate);
}
