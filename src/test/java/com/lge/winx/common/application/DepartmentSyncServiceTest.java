package com.lge.winx.common.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.port.DepartmentCommandPort;
import com.lge.winx.common.persistence.port.DepartmentQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DepartmentSyncServiceTest {

    @Mock
    private DepartmentQueryPort departmentQueryPort;
    @Mock
    private DepartmentCommandPort departmentCommandPort;

    @InjectMocks
    private DepartmentSyncService departmentSyncService;

    @Test
    @DisplayName("기존 department가 있으면 최신 값으로 동기화한다")
    void sync_updatesExistingDepartment() {
        Department department = new Department();
        department.setCode("D000123");
        department.setName("Old Dept");
        department.setSortOrder(7);

        when(departmentQueryPort.findByName("Dept A")).thenReturn(Optional.of(department));
        when(departmentCommandPort.save(any(Department.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Department result = departmentSyncService.sync("Dept A", "Dept A EN", "999");

        assertThat(result.getCode()).isEqualTo("D000123");
        assertThat(result.getName()).isEqualTo("Dept A");
        assertThat(result.getNameEn()).isEqualTo("Dept A EN");
        assertThat(result.getIsActive()).isTrue();
        assertThat(result.getUpdId()).isEqualTo("999");
    }

    @Test
    @DisplayName("기존 department가 없으면 채번해서 신규 생성한다")
    void sync_createsDepartmentWithGeneratedCode() {
        when(departmentQueryPort.findByName("Dept A")).thenReturn(Optional.empty());
        when(departmentQueryPort.findTopByCodePrefix("D")).thenReturn(Optional.empty());
        when(departmentCommandPort.save(any(Department.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Department result = departmentSyncService.sync("Dept A", "Dept A EN", "999");

        ArgumentCaptor<Department> captor = ArgumentCaptor.forClass(Department.class);
        verify(departmentCommandPort).save(captor.capture());
        assertThat(captor.getValue().getCode()).isEqualTo("D000001");
        assertThat(captor.getValue().getRegId()).isEqualTo("999");
        assertThat(captor.getValue().getUpdId()).isNull();
        assertThat(result.getCode()).isEqualTo("D000001");
    }

    @Test
    @DisplayName("department 이름이 비어 있으면 예외를 던진다")
    void sync_throwsExceptionWhenNameBlank() {
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> departmentSyncService.sync("   ", "Dept A EN", "999")
        );

        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.USER_INFORMATION_DEPARTMENT_MAPPING_NOT_FOUND);
    }
}
