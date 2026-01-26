package com.lge.winx.old.feature.measure.common.repository;

import com.lge.winx.old.domain.measure.Potential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PotentialRepository extends JpaRepository<Potential, Long> {
    
    /**
     * 특정 Folder 하위의 모든 Module별 Potential을 월별로 집계
     * 새로운 구조: 각 Potential 레코드는 한 연도의 모든 월 데이터를 포함
     * @param folderId Root Folder ID
     * @return Module별, 연도별 Potential 데이터 (월별 컬럼 포함)
     * 결과 형식: [moduleId, moduleName, year, targetAmountJan, ..., targetAmountDec, actualAmountJan, ..., actualAmountDec]
     */
    @Query("SELECT m.module.id, m.module.name, p.year, " +
           "SUM(p.targetAmountJan), SUM(p.targetAmountFeb), SUM(p.targetAmountMar), SUM(p.targetAmountApr), " +
           "SUM(p.targetAmountMay), SUM(p.targetAmountJun), SUM(p.targetAmountJul), SUM(p.targetAmountAug), " +
           "SUM(p.targetAmountSep), SUM(p.targetAmountOct), SUM(p.targetAmountNov), SUM(p.targetAmountDec), " +
           "SUM(p.actualAmountJan), SUM(p.actualAmountFeb), SUM(p.actualAmountMar), SUM(p.actualAmountApr), " +
           "SUM(p.actualAmountMay), SUM(p.actualAmountJun), SUM(p.actualAmountJul), SUM(p.actualAmountAug), " +
           "SUM(p.actualAmountSep), SUM(p.actualAmountOct), SUM(p.actualAmountNov), SUM(p.actualAmountDec) " +
           "FROM Potential p " +
           "JOIN p.measure m " +
           "WHERE m.useYn = true " +
           "AND p.useYn = true " +
           "AND m.module IS NOT NULL " +
           "AND (:folderId IS NULL OR m.rootFolder.id = :folderId) " +
           "GROUP BY m.module.id, m.module.name, p.year " +
           "ORDER BY m.module.name ASC, p.year ASC")
    List<Object[]> findMonthlyPotentialByFolderId(@Param("folderId") Long folderId);
    
    /**
     * 여러 Folder 하위의 모든 Module별 Potential을 월별로 집계
     * 새로운 구조: 각 Potential 레코드는 한 연도의 모든 월 데이터를 포함
     * @param folderIds Folder ID 리스트 (null이거나 비어있으면 모든 폴더)
     * @return Module별, 연도별 Potential 데이터 (월별 컬럼 포함)
     * 결과 형식: [moduleId, moduleName, year, targetAmountJan, ..., targetAmountDec, actualAmountJan, ..., actualAmountDec]
     */
    @Query("SELECT m.module.id, m.module.name, p.year, " +
           "SUM(p.targetAmountJan), SUM(p.targetAmountFeb), SUM(p.targetAmountMar), SUM(p.targetAmountApr), " +
           "SUM(p.targetAmountMay), SUM(p.targetAmountJun), SUM(p.targetAmountJul), SUM(p.targetAmountAug), " +
           "SUM(p.targetAmountSep), SUM(p.targetAmountOct), SUM(p.targetAmountNov), SUM(p.targetAmountDec), " +
           "SUM(p.actualAmountJan), SUM(p.actualAmountFeb), SUM(p.actualAmountMar), SUM(p.actualAmountApr), " +
           "SUM(p.actualAmountMay), SUM(p.actualAmountJun), SUM(p.actualAmountJul), SUM(p.actualAmountAug), " +
           "SUM(p.actualAmountSep), SUM(p.actualAmountOct), SUM(p.actualAmountNov), SUM(p.actualAmountDec) " +
           "FROM Potential p " +
           "JOIN p.measure m " +
           "WHERE m.useYn = true " +
           "AND p.useYn = true " +
           "AND m.module IS NOT NULL " +
           "AND (:folderIds IS NULL OR m.rootFolder.id IN :folderIds) " +
           "GROUP BY m.module.id, m.module.name, p.year " +
           "ORDER BY m.module.name ASC, p.year ASC")
    List<Object[]> findMonthlyPotentialByFolderIds(@Param("folderIds") List<Long> folderIds);
    
    /**
     * Measure ID, Potential Account ID, Year로 Potential 조회 - useYn = true만
     */
    @Query("SELECT p FROM Potential p WHERE p.measure.id = :measureId AND p.potentialAccount.id = :potentialAccountId AND p.year = :year AND p.useYn = true")
    java.util.Optional<Potential> findByMeasureIdAndPotentialAccountIdAndYear(
            @Param("measureId") Long measureId, 
            @Param("potentialAccountId") Integer potentialAccountId, 
            @Param("year") Integer year);
    
    /**
     * Measure ID, Potential Account ID, Potential Account Name, Year로 Potential 조회 - useYn = true만 (ETC용)
     */
    @Query("SELECT p FROM Potential p WHERE p.measure.id = :measureId AND p.potentialAccount.id = :potentialAccountId AND p.year = :year AND p.useYn = true " +
           "AND (:potentialAccountName IS NULL OR p.potentialAccountName = :potentialAccountName)")
    java.util.Optional<Potential> findByMeasureIdAndPotentialAccountIdAndPotentialAccountNameAndYear(
            @Param("measureId") Long measureId, 
            @Param("potentialAccountId") Integer potentialAccountId,
            @Param("potentialAccountName") String potentialAccountName,
            @Param("year") Integer year);

    /**
     * Measure ID와 Year로 Potential 목록 조회 (Potential Account 정보 포함) - useYn = true만
     */
    @Query("SELECT p FROM Potential p JOIN FETCH p.potentialAccount WHERE p.measure.id = :measureId AND p.year = :year AND p.useYn = true ORDER BY p.potentialAccount.id ASC")
    List<Potential> findByMeasureIdAndYear(
            @Param("measureId") Long measureId,
            @Param("year") Integer year);
    
    /**
     * Measure ID와 Year로 Potential 목록 조회 (Potential Account 정보 포함) - useYn = true만 (명시적 메서드)
     */
    @Query("SELECT p FROM Potential p JOIN FETCH p.potentialAccount WHERE p.measure.id = :measureId AND p.year = :year AND p.useYn = true ORDER BY p.potentialAccount.id ASC")
    List<Potential> findByMeasureIdAndYearAndUseYnTrue(
            @Param("measureId") Long measureId,
            @Param("year") Integer year);
    
    // Soft Delete 최적화: 직접 UPDATE 쿼리 사용 (단일 삭제)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Potential p SET p.useYn = false WHERE p.id = :id")
    void softDeleteById(@Param("id") Long id);
    
    // Soft Delete 최적화: 직접 UPDATE 쿼리 사용 (여러 개 삭제)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Potential p SET p.useYn = false WHERE p.id IN :ids")
    void softDeleteByIdIn(@Param("ids") List<Long> ids);
}

