package com.lge.winx.old.feature.measure.process.repository;

import com.lge.winx.old.domain.measure.GateApprover;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GateApproverRepository extends JpaRepository<GateApprover, Long> {

    // 특정 GateRequest의 모든 승인자 조회 (승인 순서대로)
    List<GateApprover> findByGateRequestIdOrderByApprovalOrderAsc(Long gateRequestId);

    // 특정 GateRequest의 특정 승인 상태 승인자 조회
    List<GateApprover> findByGateRequestIdAndApprovalStatusStatusCode(Long gateRequestId, Integer statusCode);

    // 특정 승인자의 승인 대기 중 목록 조회 (PENDING 상태)
    @Query("SELECT ga FROM GateApprover ga JOIN FETCH ga.gateRequest gr JOIN FETCH gr.measure " +
            "JOIN FETCH ga.approver JOIN FETCH ga.approvalStatus JOIN FETCH ga.approverType " +
            "WHERE ga.approver.id = :approverId AND ga.approvalStatus.statusCode = :statusCode " +
            "ORDER BY ga.requestedDate DESC")
    List<GateApprover> findByApproverIdAndApprovalStatusStatusCodeOrderByRequestedDateDesc(
            @Param("approverId") String approverId, @Param("statusCode") Integer statusCode);

    // 특정 승인자의 모든 승인 요청 조회 (모든 상태 포함)
    @Query("SELECT ga FROM GateApprover ga JOIN FETCH ga.gateRequest gr JOIN FETCH gr.measure " +
            "JOIN FETCH ga.approver JOIN FETCH ga.approvalStatus JOIN FETCH ga.approverType " +
            "WHERE ga.approver.id = :approverId " +
            "ORDER BY ga.requestedDate DESC")
    List<GateApprover> findByApproverIdOrderByRequestedDateDesc(@Param("approverId") String approverId);

    // 특정 GateRequest의 특정 승인자 조회
    Optional<GateApprover> findByGateRequestIdAndApproverId(Long gateRequestId, String approverId);

    // 특정 GateRequest의 특정 승인 순서 승인자 조회
    Optional<GateApprover> findByGateRequestIdAndApprovalOrder(Long gateRequestId, Integer approvalOrder);
}
