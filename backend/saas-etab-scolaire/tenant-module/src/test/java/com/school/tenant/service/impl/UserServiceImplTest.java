package com.school.tenant.service.impl;

import com.school.tenant.dto.request.CreateUserRequest;
import com.school.tenant.dto.response.UserResponse;
import com.school.tenant.entity.Role;
import com.school.tenant.entity.User;
import com.school.tenant.exception.BusinessException;
import com.school.tenant.exception.ResourceNotFoundException;
import com.school.tenant.mapper.UserMapper;
import com.school.tenant.repository.TenantRepository;
import com.school.tenant.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void shouldCreateTenantUser() {
        CreateUserRequest request = CreateUserRequest.builder()
                .tenantId(10L)
                .nom("Teacher One")
                .email("Teacher@school.tn ")
                .password("Secret123")
                .role(Role.ENSEIGNANT)
                .build();

        User savedUser = User.builder()
                .id(8L)
                .nom("Teacher One")
                .email("teacher@school.tn")
                .tenantId(10L)
                .role(Role.ENSEIGNANT)
                .password("hashed")
                .actif(Boolean.TRUE)
                .build();
        UserResponse response = UserResponse.builder()
                .id(8L)
                .email("teacher@school.tn")
                .role("ENSEIGNANT")
                .build();

        when(tenantRepository.existsById(10L)).thenReturn(true);
        when(userRepository.findByEmailAndTenantId("teacher@school.tn", 10L)).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(response);

        UserResponse result = userService.createUser(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User persistedUser = userCaptor.getValue();
        assertEquals("teacher@school.tn", persistedUser.getEmail());
        assertEquals("hashed", persistedUser.getPassword());
        assertEquals(Role.ENSEIGNANT, persistedUser.getRole());
        assertEquals(10L, persistedUser.getTenantId());
        assertEquals(response, result);
    }

    @Test
    void shouldRejectForbiddenManagedRole() {
        CreateUserRequest request = CreateUserRequest.builder()
                .tenantId(10L)
                .nom("Admin")
                .email("admin@school.tn")
                .password("Secret123")
                .role(Role.ADMIN_ETAB)
                .build();

        when(tenantRepository.existsById(10L)).thenReturn(true);
        when(userRepository.findByEmailAndTenantId("admin@school.tn", 10L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> userService.createUser(request));
    }

    @Test
    void shouldListUsersByTenant() {
        User user = User.builder().id(3L).tenantId(5L).email("u@school.tn").role(Role.COMPTABLE).build();
        UserResponse response = UserResponse.builder().id(3L).email("u@school.tn").role("COMPTABLE").build();

        when(tenantRepository.existsById(5L)).thenReturn(true);
        when(userRepository.findByTenantIdAndActifTrue(5L)).thenReturn(List.of(user));
        when(userMapper.toResponse(user)).thenReturn(response);

        List<UserResponse> result = userService.findByTenantId(5L);

        assertEquals(1, result.size());
        assertEquals("u@school.tn", result.get(0).getEmail());
    }

    @Test
    void shouldDeactivateUser() {
        User user = User.builder().id(6L).tenantId(5L).actif(Boolean.TRUE).build();

        when(tenantRepository.existsById(5L)).thenReturn(true);
        when(userRepository.findByIdAndTenantId(6L, 5L)).thenReturn(Optional.of(user));

        userService.deactivateUser(5L, 6L);

        assertEquals(Boolean.FALSE, user.getActif());
        verify(userRepository).save(user);
    }

    @Test
    void shouldThrowWhenTenantDoesNotExist() {
        when(tenantRepository.existsById(99L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> userService.findByTenantId(99L));
    }
}
