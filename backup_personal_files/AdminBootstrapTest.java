package com.judoclub.constantine.config;

import com.judoclub.constantine.entity.Role;
import com.judoclub.constantine.entity.User;
import com.judoclub.constantine.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AdminBootstrapTest {

    @Test
    void resetsTheSingleExistingAdminInDevelopmentWithoutCreatingAnotherAccount() {
        User existing = User.builder()
                .id(1L)
                .firstName("Admin")
                .lastName("Judo Club")
                .email("admin@judoclub.dz")
                .passwordHash("old-hash")
                .role(Role.ADMIN)
                .build();
        UserRepository users = mock(UserRepository.class);
        when(users.findByRole(Role.ADMIN)).thenReturn(List.of(existing));
        when(users.findByEmailIgnoreCase("admin@example.dz")).thenReturn(Optional.empty());
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("dev");
        AdminBootstrap bootstrap = new AdminBootstrap(
                users, encoder, "admin@example.dz", "admin1234", true,
                environment);

        assertThat(bootstrap.ensureAdmin("admin@example.dz", "admin1234", true)).isTrue();
        assertThat(existing.getEmail()).isEqualTo("admin@example.dz");
        assertThat(existing.getRole()).isEqualTo(Role.ADMIN);
        assertThat(existing.getPasswordHash()).isNotEqualTo("admin1234");
        assertThat(encoder.matches("admin1234", existing.getPasswordHash())).isTrue();
        verify(users, times(1)).save(existing);
    }

    @Test
    void rejectsAdminResetOutsideDevelopment() {
        UserRepository users = mock(UserRepository.class);
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("prod");
        AdminBootstrap bootstrap = new AdminBootstrap(
                users, new BCryptPasswordEncoder(), "admin@example.dz", "admin1234", true,
                environment);

        assertThatThrownBy(() -> bootstrap.ensureAdmin("admin@example.dz", "admin1234", true))
                .hasMessageContaining("only be reset in the dev profile");
        verifyNoInteractions(users);
    }

    @Test
    void refusesToGuessWhichAdminToResetWhenSeveralExist() {
        UserRepository users = mock(UserRepository.class);
        when(users.findByRole(Role.ADMIN)).thenReturn(List.of(
                User.builder().id(1L).role(Role.ADMIN).build(),
                User.builder().id(2L).role(Role.ADMIN).build()));
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("dev");
        AdminBootstrap bootstrap = new AdminBootstrap(
                users, new BCryptPasswordEncoder(), "admin@example.dz", "admin1234", true,
                environment);

        assertThatThrownBy(() -> bootstrap.ensureAdmin("admin@example.dz", "admin1234", true))
                .hasMessageContaining("exactly one existing ADMIN account");
        verify(users, never()).save(any());
    }
}
