package com.lab.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

class UserManagementServiceTest {
    private static final Authentication ADMIN_LOGIN = new TestingAuthenticationToken("admin@univ.edu", null);

    private final UserRepository users = mock(UserRepository.class);
    private final UserManagementService service = new UserManagementService(users);
    private User student;

    @BeforeEach
    void existingUsers() {
        student = new User("Student One", "student1@univ.edu", "hash", "S0001", 1L, 1L, Role.STUDENT);
        User admin = new User("System Admin", "admin@univ.edu", "hash", "U0001", 1L, 1L, Role.SYSTEM_ADMIN);
        when(users.findById(4L)).thenReturn(Optional.of(student));
        when(users.findById(1L)).thenReturn(Optional.of(admin));
    }

    @Test
    void blocksAndUnblocksAnotherUser() {
        assertThat(service.block(ADMIN_LOGIN, 4L).status()).isEqualTo(UserStatus.BLOCKED);
        assertThat(student.getStatus()).isEqualTo(UserStatus.BLOCKED);

        assertThat(service.unblock(ADMIN_LOGIN, 4L).status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(student.getStatus()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void softDeletesAndThenTreatsTheUserAsGone() {
        service.delete(ADMIN_LOGIN, 4L);

        assertThat(student.isDeleted()).isTrue();
        assertRejected(() -> service.block(ADMIN_LOGIN, 4L), "USER_NOT_FOUND");
        assertRejected(() -> service.delete(ADMIN_LOGIN, 4L), "USER_NOT_FOUND");
    }

    @Test
    void changesRoleOfAnotherUser() {
        UserSummaryResponse changed = service.changeRole(ADMIN_LOGIN, 4L, new RoleRequest(Role.LAB_ADMIN));

        assertThat(changed.role()).isEqualTo(Role.LAB_ADMIN);
        assertThat(student.getRole()).isEqualTo(Role.LAB_ADMIN);
    }

    @Test
    void refusesUnknownUser() {
        assertRejected(() -> service.block(ADMIN_LOGIN, 99L), "USER_NOT_FOUND");
    }

    @Test
    void refusesActionsOnOwnAccount() {
        assertRejected(() -> service.block(ADMIN_LOGIN, 1L), "OWN_ACCOUNT");
        assertRejected(() -> service.delete(ADMIN_LOGIN, 1L), "OWN_ACCOUNT");
        assertRejected(() -> service.changeRole(ADMIN_LOGIN, 1L, new RoleRequest(Role.STUDENT)), "OWN_ACCOUNT");
    }

    private static void assertRejected(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(IdentityException.class, ex -> assertThat(ex.getCode()).isEqualTo(code));
    }
}
