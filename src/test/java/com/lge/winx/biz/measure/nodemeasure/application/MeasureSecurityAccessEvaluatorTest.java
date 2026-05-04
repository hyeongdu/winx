package com.lge.winx.biz.measure.nodemeasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSecurityUserRepository;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MeasureSecurityAccessEvaluatorTest {

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private MeasureSecurityUserRepository measureSecurityUserRepository;

    @Mock
    private UserBusinessRoleResolver userBusinessRoleResolver;

    @InjectMocks
    private MeasureSecurityAccessEvaluator evaluator;

    @Test
    void whenNotSecure_viewerHasReadPermissionTrue() {
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure(10L, 1L, false, 100L)));

        MeasureSecurityAccessSnapshot snap = evaluator.evaluate(10L, 1L, 500L);

        assertThat(snap.secure()).isFalse();
        assertThat(snap.viewerHasReadPermission()).isTrue();
    }

    @Test
    void whenSecureAndOwner_viewerHasReadPermissionTrue() {
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure(10L, 1L, true, 100L)));
        when(userBusinessRoleResolver.isPmoOrAdmin(100L, 10L)).thenReturn(false);

        MeasureSecurityAccessSnapshot snap = evaluator.evaluate(10L, 1L, 100L);

        assertThat(snap.secure()).isTrue();
        assertThat(snap.viewerHasReadPermission()).isTrue();
    }

    @Test
    void whenSecureAndReader_viewerHasReadPermissionTrue() {
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure(10L, 1L, true, 100L)));
        when(userBusinessRoleResolver.isPmoOrAdmin(200L, 10L)).thenReturn(false);
        when(measureSecurityUserRepository.existsByNodeMeasureIdAndReaderId(1L, 200L)).thenReturn(true);

        MeasureSecurityAccessSnapshot snap = evaluator.evaluate(10L, 1L, 200L);

        assertThat(snap.secure()).isTrue();
        assertThat(snap.viewerHasReadPermission()).isTrue();
    }

    @Test
    void whenSecureAndNoStaffingNorReader_viewerHasReadPermissionFalse() {
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure(10L, 1L, true, 100L)));
        when(userBusinessRoleResolver.isPmoOrAdmin(999L, 10L)).thenReturn(false);
        when(measureSecurityUserRepository.existsByNodeMeasureIdAndReaderId(1L, 999L)).thenReturn(false);

        MeasureSecurityAccessSnapshot snap = evaluator.evaluate(10L, 1L, 999L);

        assertThat(snap.secure()).isTrue();
        assertThat(snap.viewerHasReadPermission()).isFalse();
    }

    @Test
    void whenSecureAndBusinessPmoOrAdmin_viewerHasReadPermissionTrue() {
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure(10L, 1L, true, 100L)));
        when(userBusinessRoleResolver.isPmoOrAdmin(300L, 10L)).thenReturn(true);
        when(measureSecurityUserRepository.existsByNodeMeasureIdAndReaderId(1L, 300L)).thenReturn(false);

        MeasureSecurityAccessSnapshot snap = evaluator.evaluate(10L, 1L, 300L);

        assertThat(snap.secure()).isTrue();
        assertThat(snap.viewerHasReadPermission()).isTrue();
    }

    @Test
    void whenBusinessMismatch_throwsInvalidRequest() {
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure(99L, 1L, false, 1L)));

        assertThatThrownBy(() -> evaluator.evaluate(10L, 1L, 1L))
                .isInstanceOfSatisfying(CustomApiException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.INVALID_REQUEST));
    }

    private static NodeMeasure measure(Long businessId, Long id, boolean secure, Long ownerId) {
        NodeMeasure m = new NodeMeasure();
        m.setId(id);
        m.setNodeBusinessId(businessId);
        m.setIsSecure(secure);
        m.setMeasureOwnerId(ownerId);
        return m;
    }
}
