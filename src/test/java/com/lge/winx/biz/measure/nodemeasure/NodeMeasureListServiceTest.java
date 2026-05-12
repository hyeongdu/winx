package com.lge.winx.biz.measure.nodemeasure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.mockito.ArgumentCaptor;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.approval.application.port.MeasureListApprovalInfoUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureListService;
import com.lge.winx.biz.measure.potential.application.common.PotentialDataConvertWithFx;
import com.lge.winx.biz.measure.potential.application.dto.PotentialDetailAmounts;
import com.lge.winx.biz.measure.shared.persistence.dto.AnnualPotentialDto;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureTaskBriefDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailRepository;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
@Slf4j
class NodeMeasureListServiceTest {

    @Mock private NodeMeasureQueryPort nodeMeasureQueryPort;
    @Mock private UserQueryPort userQueryPort;
    @Mock private UserBusinessRoleResolver userBusinessRoleResolver;
    @Mock private MeasureListApprovalInfoUseCase measureListApprovalInfoUseCase;
    @Mock private ComCodeQueryUseCase comCodeQueryUseCase;
    @Mock private MeasurePotentialDetailRepository measurePotentialDetailRepository;
    @Mock private PotentialDataConvertWithFx potentialDataConvertWithFx;

    @InjectMocks
    private NodeMeasureListService nodeMeasureListService;

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1", "N/A"));
    }

    // ── 기본 동작 ──────────────────────────────────────

    @Test
    @DisplayName("measureOwner 이름이 userId로 조회되어 응답에 포함된다")
    void getMeasures_resolvesMeasureOwnerName() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");
        item.setMeasureOwnerId(10001L);
        item.setTasks(List.of(new MeasureTaskBriefDto("IN_PROGRESS", null, null)));

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(List.of(10001L))).thenReturn(List.of(user(10001L, "Tester")));

        NodeMeasureListRequest request = request(1L, null);
        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getMeasureOwner()).isEqualTo("Tester");
        assertThat(result.getContent().get(0).getTasks()).isNotNull();
        assertThat(result.getContent().get(0).getTasks().getAction()).isEqualTo("IN_PROGRESS");
    }

    // ── annualPotential: year null ──────────────────────

    @Test
    @DisplayName("year가 null이면 annualPotential은 null이다")
    void getMeasures_yearNull_annualPotentialIsNull() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());

        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request(1L, null));

        assertThat(result.getContent().get(0).getAnnualPotential()).isNull();
    }

    // ── annualPotential: KRW ────────────────────────────

    @Test
    @DisplayName("KRW measure: 월별 합산 금액이 annualPotential로 반환된다")
    void getMeasures_krwMeasure_annualPotentialIsSumOfMonthly() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());
        when(measurePotentialDetailRepository.sumTotalAmountByNodeMeasureIdsAndYear(anyList(), eq(2026), any()))
                .thenReturn(List.of(annualDto(1L,
                        new BigDecimal("100.00"), new BigDecimal("200.00"), null, null,
                        null, null, null, null, null, null, null, null)));

        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request(1L, 2026));

        // 100 + 200 = 300
        assertThat(result.getContent().get(0).getAnnualPotential()).isEqualTo(300L);
    }

    @Test
    @DisplayName("KRW measure: 월별 금액이 모두 null이면 annualPotential은 0이다")
    void getMeasures_krwMeasure_allMonthsNull_annualPotentialIsZero() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());
        when(measurePotentialDetailRepository.sumTotalAmountByNodeMeasureIdsAndYear(anyList(), eq(2026), any()))
                .thenReturn(List.of(annualDto(1L,
                        null, null, null, null, null, null,
                        null, null, null, null, null, null)));

        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request(1L, 2026));

        assertThat(result.getContent().get(0).getAnnualPotential()).isEqualTo(0L);
    }

    // ── annualPotential: non-KRW ────────────────────────

    @Test
    @DisplayName("USD measure: convertList로 KRW 환산된 totalAmount가 annualPotential로 반환된다")
    void getMeasures_usdMeasure_annualPotentialIsConvertedTotal() {
        NodeMeasureListItemDto item = listItem(1L, "USD");

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());
        when(measurePotentialDetailRepository.sumTotalAmountByNodeMeasureIdsAndYear(anyList(), eq(2026), any()))
                .thenReturn(List.of(annualDto(1L,
                        new BigDecimal("500.00"), null, null, null,
                        null, null, null, null, null, null, null, null)));

        PotentialDetailAmounts converted = PotentialDetailAmounts.builder()
                .id(1L).year(2026)
                .amountJan(new BigDecimal("650000.00"))
                .totalAmount(new BigDecimal("650000.00"))
                .build();
        when(potentialDataConvertWithFx.convertList(anyList(), eq(1L), eq("USD"), eq("KRW")))
                .thenReturn(List.of(converted));

        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request(1L, 2026));

        assertThat(result.getContent().get(0).getAnnualPotential()).isEqualTo(650000L);
    }

    @Test
    @DisplayName("non-KRW measure: convertList는 currency별로 한 번씩 호출된다")
    void getMeasures_usdMeasure_convertListCalledOncePerCurrency() {
        NodeMeasureListItemDto item1 = listItem(1L, "USD");
        NodeMeasureListItemDto item2 = listItem(2L, "USD");

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item1, item2), PageRequest.of(0, 20), 2);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());
        when(measurePotentialDetailRepository.sumTotalAmountByNodeMeasureIdsAndYear(anyList(), eq(2026), any()))
                .thenReturn(List.of(
                        annualDto(1L, new BigDecimal("100.00"), null, null, null, null, null, null, null, null, null, null, null),
                        annualDto(2L, new BigDecimal("200.00"), null, null, null, null, null, null, null, null, null, null, null)));

        PotentialDetailAmounts converted1 = PotentialDetailAmounts.builder().id(1L).year(2026)
                .amountJan(new BigDecimal("130000.00")).totalAmount(new BigDecimal("130000.00")).build();
        PotentialDetailAmounts converted2 = PotentialDetailAmounts.builder().id(2L).year(2026)
                .amountJan(new BigDecimal("260000.00")).totalAmount(new BigDecimal("260000.00")).build();
        when(potentialDataConvertWithFx.convertList(anyList(), eq(1L), eq("USD"), eq("KRW")))
                .thenReturn(List.of(converted1, converted2));

        nodeMeasureListService.getMeasures(request(1L, 2026));

        // USD 그룹은 1회 convertList 호출
        verify(potentialDataConvertWithFx).convertList(anyList(), eq(1L), eq("USD"), eq("KRW"));
    }

    @Test
    @DisplayName("DB에 potential 데이터가 없는 measure는 annualPotential이 null이다")
    void getMeasures_noPotentialData_annualPotentialIsNull() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());
        when(measurePotentialDetailRepository.sumTotalAmountByNodeMeasureIdsAndYear(anyList(), eq(2026), any()))
                .thenReturn(Collections.emptyList());

        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request(1L, 2026));

        assertThat(result.getContent().get(0).getAnnualPotential()).isNull();
    }

    // ── DROP 상태 task 제외 ──────────────────────────────────

    @Test
    @DisplayName("DROP 상태 Measure는 repo에서 task가 조회되지 않아 응답에서 tasks가 null이다")
    void getMeasures_dropMeasure_tasksIsNull() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");
        item.setMeasureStatusCode("02"); // DROP — repo의 nonDropIds 필터로 tasks가 조회되지 않음

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());

        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request(1L, null));

        assertThat(result.getContent().get(0).getTasks()).isNull();
    }

    @Test
    @DisplayName("tasks.* 정렬 요청 시 DROP 상태 Measure의 tasks는 null이다")
    void getMeasures_dropMeasure_withTaskSort_tasksIsNull() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");
        item.setMeasureStatusCode("02"); // DROP — tasks 정렬 JOIN에서 CASE WHEN으로 null 처리됨

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());

        NodeMeasureListRequest req = request(1L, null);
        req.setSort("tasks.action,asc");
        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(req);

        assertThat(result.getContent().get(0).getTasks()).isNull();
    }

    // ── year 필터 전달 ──────────────────────────────────────

    @Test
    @DisplayName("year가 있으면 findAll에 해당 year를 포함한 request가 전달된다")
    void getMeasures_withYear_passesYearInRequestToPort() {
        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(listItem(1L, "KRW")), PageRequest.of(0, 20), 1);
        ArgumentCaptor<NodeMeasureListRequest> captor = ArgumentCaptor.forClass(NodeMeasureListRequest.class);
        when(nodeMeasureQueryPort.findAll(any(), captor.capture(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());
        when(measurePotentialDetailRepository.sumTotalAmountByNodeMeasureIdsAndYear(anyList(), eq(2026), any()))
                .thenReturn(Collections.emptyList());

        nodeMeasureListService.getMeasures(request(1L, 2026));

        assertThat(captor.getValue().getYear()).isEqualTo(2026);
    }

    @Test
    @DisplayName("year가 null이면 findAll에 year=null인 request가 전달된다")
    void getMeasures_withoutYear_passesNullYearInRequestToPort() {
        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(listItem(1L, "KRW")), PageRequest.of(0, 20), 1);
        ArgumentCaptor<NodeMeasureListRequest> captor = ArgumentCaptor.forClass(NodeMeasureListRequest.class);
        when(nodeMeasureQueryPort.findAll(any(), captor.capture(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());

        nodeMeasureListService.getMeasures(request(1L, null));

        assertThat(captor.getValue().getYear()).isNull();
    }

    @Test
    @DisplayName("year가 있으면 annualPotential 계산과 year 전달이 함께 동작한다")
    void getMeasures_withYear_annualPotentialAndYearBothWork() {
        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(listItem(1L, "KRW")), PageRequest.of(0, 20), 1);
        ArgumentCaptor<NodeMeasureListRequest> captor = ArgumentCaptor.forClass(NodeMeasureListRequest.class);
        when(nodeMeasureQueryPort.findAll(any(), captor.capture(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());
        when(measurePotentialDetailRepository.sumTotalAmountByNodeMeasureIdsAndYear(anyList(), eq(2025), any()))
                .thenReturn(List.of(annualDto(1L,
                        new BigDecimal("1000.00"), null, null, null,
                        null, null, null, null, null, null, null, null)));

        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request(1L, 2025));

        assertThat(captor.getValue().getYear()).isEqualTo(2025);
        assertThat(result.getContent().get(0).getAnnualPotential()).isEqualTo(1000L);
    }

    // ── canSubmit ─────────────────────────────────────────

    @Test
    @DisplayName("PMO/ADMIN 역할이면 measureOwner가 아니어도 canSubmit이 true이다")
    void getMeasures_pmoOrAdmin_canSubmitIsTrue() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");
        item.setMeasureOwnerId(99999L); // 현재 유저(1L)와 다른 owner

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());
        when(userBusinessRoleResolver.isPmoOrAdmin(1L, 1L)).thenReturn(true);

        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request(1L, null));

        assertThat(result.getContent().get(0).getCanSubmit()).isTrue();
    }

    @Test
    @DisplayName("현재 유저가 measureOwner이면 canSubmit이 true이다")
    void getMeasures_currentUserIsOwner_canSubmitIsTrue() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");
        item.setMeasureOwnerId(1L); // 현재 유저(1L)와 동일

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());
        when(userBusinessRoleResolver.isPmoOrAdmin(1L, 1L)).thenReturn(false);

        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request(1L, null));

        assertThat(result.getContent().get(0).getCanSubmit()).isTrue();
    }

    @Test
    @DisplayName("PMO/ADMIN도 아니고 measureOwner도 아니면 canSubmit이 false이다")
    void getMeasures_notPmoAdminNotOwner_canSubmitIsFalse() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");
        item.setMeasureOwnerId(99999L); // 현재 유저(1L)와 다른 owner

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());
        when(userBusinessRoleResolver.isPmoOrAdmin(1L, 1L)).thenReturn(false);

        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request(1L, null));

        assertThat(result.getContent().get(0).getCanSubmit()).isFalse();
    }

    // ── keyword 검색 ──────────────────────────────────────

    @Test
    @DisplayName("keyword가 있으면 owner 이름과 department 이름 모두 조회한다")
    void getMeasures_withKeyword_callsOwnerAndDepartmentSearch() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(userQueryPort.findIdsByNameContaining("영업")).thenReturn(List.of(10001L));
        when(comCodeQueryUseCase.findDepartmentCodesByNameContaining("영업")).thenReturn(List.of("D001", "D002"));
        when(nodeMeasureQueryPort.findAll(any(), any(), eq(List.of(10001L)), eq(List.of("D001", "D002")))).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());

        NodeMeasureListRequest req = request(1L, null);
        req.setKeyword("영업");
        nodeMeasureListService.getMeasures(req);

        verify(userQueryPort).findIdsByNameContaining("영업");
        verify(comCodeQueryUseCase).findDepartmentCodesByNameContaining("영업");
    }

    @Test
    @DisplayName("keyword가 null이면 owner 이름과 department 이름 조회를 호출하지 않는다")
    void getMeasures_withoutKeyword_doesNotCallNameSearches() {
        NodeMeasureListItemDto item = listItem(1L, "KRW");

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any(), eq(null), eq(null))).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());
        when(userQueryPort.findAllById(any())).thenReturn(Collections.emptyList());

        nodeMeasureListService.getMeasures(request(1L, null));

        verify(userQueryPort, org.mockito.Mockito.never()).findIdsByNameContaining(anyString());
        verify(comCodeQueryUseCase, org.mockito.Mockito.never()).findDepartmentCodesByNameContaining(anyString());
    }

    // ── helpers ──────────────────────────────────────────

    private NodeMeasureListItemDto listItem(Long id, String currencyCode) {
        NodeMeasureListItemDto item = new NodeMeasureListItemDto();
        item.setId(id);
        item.setTrackingId("M" + String.format("%05d", id));
        item.setName("Measure " + id);
        item.setMeasureStatusCode("00");
        item.setCurrencyCode(currencyCode);
        item.setIsSecure(Boolean.FALSE);
        item.setRegDtm(LocalDateTime.now());
        return item;
    }

    private User user(Long id, String name) {
        User u = new User();
        u.setId(id);
        u.setName(name);
        return u;
    }

    private NodeMeasureListRequest request(Long businessId, Integer year) {
        NodeMeasureListRequest req = new NodeMeasureListRequest();
        req.setPage(0);
        req.setSize(20);
        req.setBusinessId(businessId);
        req.setYear(year);
        return req;
    }

    private AnnualPotentialDto annualDto(Long measureId,
            BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr,
            BigDecimal may, BigDecimal jun, BigDecimal jul, BigDecimal aug,
            BigDecimal sep, BigDecimal oct, BigDecimal nov, BigDecimal dec) {
        return new AnnualPotentialDto(measureId, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
    }
}
