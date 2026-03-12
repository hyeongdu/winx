package com.lge.winx.fx.persistence.repository;

import com.lge.winx.fx.persistence.entity.ExchangeRate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExchangeRateJpaRepository extends JpaRepository<ExchangeRate, Long> {

    /** 전체 공용만 조회 (node_business_id IS NULL) */
    @Query("SELECT e FROM ExchangeRate e WHERE e.year BETWEEN :startYear AND :endYear "
            + "AND e.fromCurrencyCode = :fromCode AND e.toCurrencyCode = :toCode "
            + "AND e.subsidiary = :subsidiary AND e.exchangeTypeCode = :exchangeType "
            + "AND e.nodeBusinessId IS NULL ORDER BY e.year ASC")
    List<ExchangeRate> findGlobalRates(
            @Param("startYear") int startYear,
            @Param("endYear") int endYear,
            @Param("fromCode") String fromCode,
            @Param("toCode") String toCode,
            @Param("subsidiary") String subsidiary,
            @Param("exchangeType") String exchangeType);

    /** 비즈니스 또는 전체 공용 조회 (Fallback: 전용 우선 후 글로벌) */
    @Query("SELECT e FROM ExchangeRate e WHERE e.year BETWEEN :startYear AND :endYear "
            + "AND e.fromCurrencyCode = :fromCode AND e.toCurrencyCode = :toCode "
            + "AND e.subsidiary = :subsidiary AND e.exchangeTypeCode = :exchangeType "
            + "AND (e.nodeBusinessId = :nodeBusinessId OR e.nodeBusinessId IS NULL) ORDER BY e.year ASC")
    List<ExchangeRate> findRatesWithFallback(
            @Param("startYear") int startYear,
            @Param("endYear") int endYear,
            @Param("fromCode") String fromCode,
            @Param("toCode") String toCode,
            @Param("subsidiary") String subsidiary,
            @Param("exchangeType") String exchangeType,
            @Param("nodeBusinessId") Long nodeBusinessId);
}
