package com.lge.winx.account.access.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.persistence.port.UserBusinessAssignmentQueryPort;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.account.user.enums.Role;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserBusinessQueryServiceTest {

    @Mock
    private UserBusinessQueryPort userBusinessQueryPort;

    @Mock
    private UserBusinessAssignmentQueryPort userBusinessAssignmentQueryPort;

    @InjectMocks
    private UserBusinessQueryService userBusinessQueryService;

    @Test
    void findActiveUserIdsByBusinessIdAndRoles_returnsEmpty_whenBusinessIdIsNull() {
        List<Long> result = userBusinessQueryService.findActiveUserIdsByBusinessIdAndRoles(null, List.of(Role.PMO));

        assertThat(result).isEmpty();
        verify(userBusinessAssignmentQueryPort, never()).findActiveUserIdsByBusinessIdAndRoleCodes(org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void findActiveUserIdsByBusinessIdAndRoles_returnsEmpty_whenRolesIsNullOrEmpty() {
        List<Long> nullRolesResult = userBusinessQueryService.findActiveUserIdsByBusinessIdAndRoles(10L, null);
        List<Long> emptyRolesResult = userBusinessQueryService.findActiveUserIdsByBusinessIdAndRoles(10L, List.of());

        assertThat(nullRolesResult).isEmpty();
        assertThat(emptyRolesResult).isEmpty();
        verify(userBusinessAssignmentQueryPort, never()).findActiveUserIdsByBusinessIdAndRoleCodes(org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void findActiveUserIdsByBusinessIdAndRoles_returnsEmpty_whenAllRolesAreNull() {
        List<Long> result =
                userBusinessQueryService.findActiveUserIdsByBusinessIdAndRoles(10L, Arrays.asList((Role) null));

        assertThat(result).isEmpty();
        verify(userBusinessAssignmentQueryPort, never()).findActiveUserIdsByBusinessIdAndRoleCodes(org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void findActiveUserIdsByBusinessIdAndRoles_mapsDistinctRoleCodesAndDelegates() {
        when(userBusinessAssignmentQueryPort.findActiveUserIdsByBusinessIdAndRoleCodes(20L, List.of("05", "06")))
                .thenReturn(List.of(101L, 202L));

        List<Long> result = userBusinessQueryService.findActiveUserIdsByBusinessIdAndRoles(
                20L, Arrays.asList(Role.PMO, null, Role.ADMIN, Role.PMO));

        assertThat(result).containsExactly(101L, 202L);
        verify(userBusinessAssignmentQueryPort).findActiveUserIdsByBusinessIdAndRoleCodes(20L, List.of("05", "06"));
    }

    @Test
    void findActiveUserIdsByBusinessIdWithAssignedRole_returnsEmpty_whenBusinessIdIsNull() {
        List<Long> result = userBusinessQueryService.findActiveUserIdsByBusinessIdWithAssignedRole(null);

        assertThat(result).isEmpty();
        verify(userBusinessAssignmentQueryPort, never()).findActiveUserIdsByBusinessIdWithAssignedRole(org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void findActiveUserIdsByBusinessIdWithAssignedRole_delegatesToPort() {
        when(userBusinessAssignmentQueryPort.findActiveUserIdsByBusinessIdWithAssignedRole(30L))
                .thenReturn(List.of(3001L, 3002L));

        List<Long> result = userBusinessQueryService.findActiveUserIdsByBusinessIdWithAssignedRole(30L);

        assertThat(result).containsExactly(3001L, 3002L);
        verify(userBusinessAssignmentQueryPort).findActiveUserIdsByBusinessIdWithAssignedRole(30L);
    }
}
