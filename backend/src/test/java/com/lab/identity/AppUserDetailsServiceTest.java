package com.lab.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;

class AppUserDetailsServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final AppUserDetailsService service = new AppUserDetailsService(users);

    @Test
    void findsUserWhateverTheEmailCaseAndSpacing() {
        User student = new User("Student One", "student1@univ.edu", "hash", "S0001", 1L, 1L, Role.STUDENT);
        when(users.findByEmail("student1@univ.edu")).thenReturn(Optional.of(student));

        UserDetails details = service.loadUserByUsername(" Student1@UNIV.edu ");

        assertThat(details.getUsername()).isEqualTo("student1@univ.edu");
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_STUDENT");
        assertThat(details.isEnabled()).isTrue();
    }
}
