package com.lge.winx.biz.measure.nodemeasure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.alarm.application.port.MeasureCreatedStatusChangeAlarmNotifyUseCase;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.dto.InitiativeOwnerContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeOwnerContextQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodePathQueryPort;
import com.lge.winx.biz.measure.measurelog.application.port.MeasureUnifiedLogUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureCommandService;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureCreateCommand;
import com.lge.winx.biz.measure.nodemeasure.domain.TrackingIdGenerator;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class NodeMeasureCommandServiceUnitTest {

    @Mock
    private NodeMeasureCommandPort nodeMeasureCommandPort;

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private InitiativeContextQueryPort initiativeContextQueryPort;

    @Mock
    private MeasureUnifiedLogUseCase measureUnifiedLogUseCase;

    @Mock
    private TrackingIdGenerator trackingIdGenerator;

    @Mock
    private TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;

    @Mock
    private InitiativeOwnerContextQueryUseCase initiativeOwnerContextQueryUseCase;

    @Mock
    private NodePathQueryPort nodePathQueryPort;

    @Mock
    private MeasureCreatedStatusChangeAlarmNotifyUseCase measureCreatedStatusChangeAlarmNotifyUseCase;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    @InjectMocks
    private NodeMeasureCommandService nodeMeasureCommandService;

    @BeforeEach
    void setUpSecurityContext() {
        // principal을 "1"로 설정해 ContextInfoUtil.getContextMemberNoToLong() == 1L 이 되도록 함
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("1", "N/A", Collections.emptyList())
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // =====================================================================
    // 테스트 케이스 1: 필수 필드 누락 시 예외
    // =====================================================================

    @Test
    @DisplayName("name이 null인 요청은 CustomApiException을 던진다")
    void create_throwsWhenRequiredFieldMissing() {
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setBusinessId(1L);
        request.setMeasureOwnerId(2L);
        // name 미설정 → null

        assertThatThrownBy(() -> nodeMeasureCommandService.create(request))
                .isInstanceOf(CustomApiException.class);
    }

    // =====================================================================
    // 테스트 케이스 2: 중복 Measure 이름 시 예외
    // =====================================================================

    @Test
    @DisplayName("동일 Initiative 하위에 같은 이름의 Measure가 존재하면 CustomApiException을 던진다")
    void create_throwsWhenDuplicateMeasureName() {
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setBusinessId(1L);
        request.setInitiativeId(10L);
        request.setName("Duplicate Measure");
        request.setMeasureOwnerId(2L);

        when(nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(10L, "Duplicate Measure"))
                .thenReturn(true);

        assertThatThrownBy(() -> nodeMeasureCommandService.create(request))
                .isInstanceOf(CustomApiException.class);
    }

    // =====================================================================
    // 테스트 케이스 3: 유저 조회 실패 시 예외
    // =====================================================================

    @Test
    @DisplayName("userExistenceUseCase.findById가 empty를 반환하면 CustomApiException을 던진다")
    void create_throwsWhenUserNotFound() {
        // Given
        CreateNodeMeasureRequest request = buildValidRequestWithInitiative();

        InitiativeContextDto context = buildMatchingContext(request);

        when(nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(anyLong(), anyString()))
                .thenReturn(false);
        // resolveInitiativeContext 단계에서 1회 호출
        when(initiativeContextQueryPort.findContextByInitiativeId(request.getInitiativeId()))
                .thenReturn(Optional.of(context));
        when(initiativeOwnerContextQueryUseCase.getOwnerContext(request.getInitiativeId()))
                .thenReturn(new InitiativeOwnerContextDto());
        when(trackingIdGenerator.generate()).thenReturn("M00001");

        // 유저 조회 실패 시뮬레이션 (measureOwnerId = 2L)
        when(userExistenceUseCase.findById(2L)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> nodeMeasureCommandService.create(request))
                .isInstanceOf(CustomApiException.class);
    }

    // =====================================================================
    // 테스트 케이스 4: 정상 생성 - departmentCode/legalEntityCode command에 반영 검증
    // =====================================================================

    @Test
    @DisplayName("정상 요청 시 User의 departmentCode와 legalEntityCode가 command에 세팅되어 save가 호출된다")
    void create_success_withDepartmentAndLegalEntityCode() {
        // Given
        CreateNodeMeasureRequest request = buildValidRequestWithInitiative();

        InitiativeContextDto context = buildMatchingContext(request);

        when(nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(anyLong(), anyString()))
                .thenReturn(false);
        // resolveInitiativeContext 1회 + create() 내부 log용 1회 = 총 2회 호출
        when(initiativeContextQueryPort.findContextByInitiativeId(request.getInitiativeId()))
                .thenReturn(Optional.of(context));
        when(initiativeOwnerContextQueryUseCase.getOwnerContext(request.getInitiativeId()))
                .thenReturn(new InitiativeOwnerContextDto());
        when(trackingIdGenerator.generate()).thenReturn("M00002");

        User creator = new User();
        creator.setId(2L);
        creator.setDepartmentCode("DEPT01");
        creator.setLegalEntityCode("LE01");
        when(userExistenceUseCase.findById(2L)).thenReturn(Optional.of(creator));
        when(nodeMeasureCommandPort.save(any(), anyString())).thenReturn(100L);
        when(nodePathQueryPort.findMeasurePath(anyLong())).thenReturn(Optional.empty());

        // When
        Long result = nodeMeasureCommandService.create(request);

        // Then
        assertThat(result).isEqualTo(100L);

        ArgumentCaptor<NodeMeasureCreateCommand> commandCaptor =
                ArgumentCaptor.forClass(NodeMeasureCreateCommand.class);
        verify(nodeMeasureCommandPort).save(commandCaptor.capture(), anyString());

        NodeMeasureCreateCommand capturedCommand = commandCaptor.getValue();
        assertThat(capturedCommand.getDepartmentCode()).isEqualTo("DEPT01");
        assertThat(capturedCommand.getLegalEntityCode()).isEqualTo("LE01");
    }

    // =====================================================================
    // 테스트 케이스 5: initiativeId null → TempContext로 보정
    // =====================================================================

    @Test
    @DisplayName("initiativeId가 null이면 TempContext로 context를 보정하고 save를 호출한다")
    void create_whenInitiativeIdNull_appliesTempContext() {
        // Given: initiativeId 없는 요청
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setBusinessId(1L);
        request.setName("Measure A");
        request.setMeasureOwnerId(2L);

        InitiativeContextDto tempContext = new InitiativeContextDto();
        tempContext.setModuleId(11L);
        tempContext.setWorkstreamId(12L);
        tempContext.setProjectId(13L);
        tempContext.setInitiativeId(14L);

        when(nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(null, "Measure A"))
                .thenReturn(false);
        when(tempInitiativeContextQueryUseCase.getTempContext(1L)).thenReturn(tempContext);
        when(trackingIdGenerator.generate()).thenReturn("M00003");

        User creator = new User();
        creator.setId(2L);
        when(userExistenceUseCase.findById(2L)).thenReturn(Optional.of(creator));
        when(nodeMeasureCommandPort.save(any(), anyString())).thenReturn(200L);

        // TMP context로 보정된 initiativeId(14L)로 log용 조회
        InitiativeContextDto logContext = new InitiativeContextDto();
        logContext.setModuleId(11L);
        logContext.setInitiativeId(14L);
        when(initiativeContextQueryPort.findContextByInitiativeId(14L))
                .thenReturn(Optional.of(logContext));
        when(nodePathQueryPort.findMeasurePath(anyLong())).thenReturn(Optional.empty());

        // When
        nodeMeasureCommandService.create(request);

        // Then
        verify(tempInitiativeContextQueryUseCase).getTempContext(1L);
        verify(nodeMeasureCommandPort).save(any(), anyString());
    }

    // =====================================================================
    // 헬퍼 메서드
    // =====================================================================

    /**
     * initiativeId(10L)가 포함된 정상 요청 객체를 생성한다.
     */
    private CreateNodeMeasureRequest buildValidRequestWithInitiative() {
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setBusinessId(1L);
        request.setModuleId(11L);
        request.setWorkstreamId(12L);
        request.setProjectId(13L);
        request.setInitiativeId(10L);
        request.setName("Measure Test");
        request.setMeasureOwnerId(2L);
        return request;
    }

    /**
     * 요청 DTO의 모든 컨텍스트 필드와 일치하는 InitiativeContextDto를 생성한다.
     * validateContextWhenInitiativePresent 검증을 통과시키기 위해 businessId 포함.
     */
    private InitiativeContextDto buildMatchingContext(CreateNodeMeasureRequest request) {
        InitiativeContextDto context = new InitiativeContextDto();
        context.setBusinessId(request.getBusinessId());
        context.setModuleId(request.getModuleId());
        context.setWorkstreamId(request.getWorkstreamId());
        context.setProjectId(request.getProjectId());
        context.setInitiativeId(request.getInitiativeId());
        return context;
    }
}
