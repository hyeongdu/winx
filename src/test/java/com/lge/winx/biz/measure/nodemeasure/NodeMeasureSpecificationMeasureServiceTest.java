package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationMeasureResponse;
import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureSpecificationMeasureService;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NodeMeasureSpecificationMeasureServiceTest {

    @Mock
    private NodeMeasureRepository nodeMeasureRepository;

    @Mock
    private UserQueryPort userQueryPort;

    @Mock
    private LookUpCodeQueryPort lookUpCodeQueryPort;

    @Mock
    private MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @InjectMocks
    private NodeMeasureSpecificationMeasureService nodeMeasureSpecificationMeasureService;

    @Test
    void getSpecificationMeasure_mapsFields() {
        NodeMeasure measure = createMeasure();
        doNothing()
                .when(measureSecurityContentAccessEnsureUseCase)
                .ensureCurrentUserMayViewMeasureData(anyLong(), anyLong());

        when(nodeMeasureRepository.findById(1L)).thenReturn(Optional.of(measure));
        when(userQueryPort.findAllById(List.of(10L, 11L))).thenReturn(List.of(
                createUser(10L, "Leader"),
                createUser(11L, "Controller")
        ));
        when(lookUpCodeQueryPort.findMeasureFrequencyByCode("FREQ01")).thenReturn(Optional.of(createFrequency()));
        when(lookUpCodeQueryPort.findMeasureCustomizedByCode("CUST01")).thenReturn(Optional.of(createCustomized()));
        when(lookUpCodeQueryPort.findMeasureAccountByCode("ACC01")).thenReturn(Optional.of(createAccount()));

        SpecificationMeasureResponse response = nodeMeasureSpecificationMeasureService.getSpecificationMeasure(1L, "ko");

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("M00001", response.getTrackingId());
        assertNotNull(response.getModuleLeader());
        assertEquals(10L, response.getModuleLeader().getId());
        assertEquals("Leader", response.getModuleLeader().getName());
        assertNotNull(response.getModuleController());
        assertEquals(11L, response.getModuleController().getId());
        assertEquals("Controller", response.getModuleController().getName());
        assertNotNull(response.getMeasureFrequency());
        assertEquals("FREQ01", response.getMeasureFrequency().getCode());
        assertEquals("Monthly", response.getMeasureFrequency().getName());
        assertNotNull(response.getMeasureCustomized());
        assertEquals("CUST01", response.getMeasureCustomized().getCode());
        assertEquals("Not applicable", response.getMeasureCustomized().getName());
        assertNotNull(response.getMeasureAccount());
        assertEquals("ACC01", response.getMeasureAccount().getCode());
        assertEquals("Operation Income", response.getMeasureAccount().getName());
        assertEquals("desc", response.getDescription());
        assertEquals("assumption", response.getAssumptionOfMeasure());
    }

    private NodeMeasure createMeasure() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(1L);
        measure.setNodeBusinessId(99L);
        measure.setTrackingId("M00001");
        measure.setModuleLeaderId(10L);
        measure.setModuleControllerId(11L);
        measure.setMeasureFrequencyCode("FREQ01");
        measure.setMeasureCustomizedCode("CUST01");
        measure.setMeasureAccountCode("ACC01");
        measure.setDescription("desc");
        measure.setAssumptionOfMeasure("assumption");
        return measure;
    }

    private User createUser(Long id, String name) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        return user;
    }

    private MeasureFrequency createFrequency() {
        MeasureFrequency frequency = new MeasureFrequency();
        frequency.setCode("FREQ01");
        frequency.setName("Monthly");
        frequency.setNameEn("Monthly");
        return frequency;
    }

    private MeasureCustomized createCustomized() {
        MeasureCustomized customized = new MeasureCustomized();
        customized.setCode("CUST01");
        customized.setName("Not applicable");
        return customized;
    }

    private MeasureAccount createAccount() {
        MeasureAccount account = new MeasureAccount();
        account.setCode("ACC01");
        account.setName("Operation Income");
        account.setNameEn("Operation Income");
        return account;
    }
}
