package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSecurityUser;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeasureSecurityUserRepository extends JpaRepository<MeasureSecurityUser, Long> {

    List<MeasureSecurityUser> findByNodeMeasureIdOrderByIdAsc(Long nodeMeasureId);

    boolean existsByNodeMeasureIdAndReaderId(Long nodeMeasureId, Long readerId);

    /**
     * 벌크 삭제. INSERT 치환 전에 DB·영속성 컨텍스트와 맞추기 위해 flush/clear를 수행한다.
     * (기본 derived delete만 쓰면 동일 트랜잭션에서 곧바로 save 시 uk_measure_reader 중복이 날 수 있음)
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from MeasureSecurityUser m where m.nodeMeasureId = :nodeMeasureId")
    void deleteByNodeMeasureId(@Param("nodeMeasureId") Long nodeMeasureId);
}
