package com.school.tenant.service.impl;

import com.school.tenant.dto.request.CreateTenantRequest;
import com.school.tenant.dto.response.TenantResponse;
import com.school.tenant.dto.stats.TenantStatisticsResponse;
import com.school.tenant.entity.Role;
import com.school.tenant.entity.Tenant;
import com.school.tenant.entity.User;
import com.school.tenant.exception.DuplicateSlugException;
import com.school.tenant.exception.ResourceNotFoundException;
import com.school.tenant.mapper.TenantMapper;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantServiceImplTest {

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TenantMapper tenantMapper;

    @InjectMocks
    private TenantServiceImpl tenantService;

    @Test
    void shouldCreateTenantWithAdminAndLogoUrl() {
        CreateTenantRequest request = CreateTenantRequest.builder()
                .nom("Ecole pilote")
                .slug("ECOLE-PILOTE")
                .adminEmail("Admin@School.tn ")
                .adminPassword("Password123")
                .logoUrl(" https://cdn.school/logo.png ")
                .build();

        Tenant mappedTenant = Tenant.builder().build();
        Tenant savedTenant = Tenant.builder()
                .id(12L)
                .nom("Ecole pilote")
                .slug("ecole-pilote")
                .dbSchema("tenant_ecole_pilote")
                .logoUrl("https://cdn.school/logo.png")
                .actif(Boolean.TRUE)
                .build();
        TenantResponse response = TenantResponse.builder()
                .id(12L)
                .slug("ecole-pilote")
                .dbSchema("tenant_ecole_pilote")
                .logoUrl("https://cdn.school/logo.png")
                .actif(Boolean.TRUE)
                .build();

        when(tenantRepository.existsBySlug("ecole-pilote")).thenReturn(false);
        when(tenantMapper.toEntity(request)).thenReturn(mappedTenant);
        when(tenantRepository.save(any(Tenant.class))).thenReturn(savedTenant);
        when(userRepository.findByEmailAndTenantId("admin@school.tn", 12L)).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Password123")).thenReturn("hashed-password");
        when(tenantMapper.toResponse(savedTenant)).thenReturn(response);

        TenantResponse result = tenantService.createTenantWithAdmin(request);

        ArgumentCaptor<Tenant> tenantCaptor = ArgumentCaptor.forClass(Tenant.class);
        verify(tenantRepository).save(tenantCaptor.capture());
        Tenant persistedTenant = tenantCaptor.getValue();
        assertEquals("ecole-pilote", persistedTenant.getSlug());
        assertEquals("tenant_ecole_pilote", persistedTenant.getDbSchema());
        assertEquals("https://cdn.school/logo.png", persistedTenant.getLogoUrl());
        assertEquals(Boolean.TRUE, persistedTenant.getActif());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User persistedAdmin = userCaptor.getValue();
        assertEquals("admin@school.tn", persistedAdmin.getEmail());
        assertEquals("hashed-password", persistedAdmin.getPassword());
        assertEquals(Role.ADMIN_ETAB, persistedAdmin.getRole());
        assertEquals(12L, persistedAdmin.getTenantId());

        assertEquals(response, result);
    }

    @Test
    void shouldNormalizeBlankLogoUrlToNull() {
        CreateTenantRequest request = CreateTenantRequest.builder()
                .nom("School")
                .slug("School")
                .adminEmail("admin@school.tn")
                .adminPassword("Password123")
                .logoUrl("   ")
                .build();

        Tenant mappedTenant = Tenant.builder().build();
        Tenant savedTenant = Tenant.builder().id(9L).build();

        when(tenantRepository.existsBySlug("school")).thenReturn(false);
        when(tenantMapper.toEntity(request)).thenReturn(mappedTenant);
        when(tenantRepository.save(any(Tenant.class))).thenReturn(savedTenant);
        when(userRepository.findByEmailAndTenantId("admin@school.tn", 9L)).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Password123")).thenReturn("hashed");
        when(tenantMapper.toResponse(savedTenant)).thenReturn(TenantResponse.builder().id(9L).build());

        tenantService.createTenantWithAdmin(request);

        ArgumentCaptor<Tenant> tenantCaptor = ArgumentCaptor.forClass(Tenant.class);
        verify(tenantRepository).save(tenantCaptor.capture());
        assertNull(tenantCaptor.getValue().getLogoUrl());
    }

    @Test
    void shouldRejectDuplicateSlug() {
        CreateTenantRequest request = CreateTenantRequest.builder()
                .nom("School")
                .slug("existing")
                .adminEmail("admin@school.tn")
                .adminPassword("Password123")
                .build();

        when(tenantRepository.existsBySlug("existing")).thenReturn(true);

        assertThrows(DuplicateSlugException.class, () -> tenantService.createTenantWithAdmin(request));
    }

    @Test
    void shouldReturnGlobalStatistics() {
        when(tenantRepository.count()).thenReturn(4L);
        when(tenantRepository.countByActif(Boolean.TRUE)).thenReturn(3L);
        when(userRepository.count()).thenReturn(20L);
        for (Role role : Role.values()) {
            when(userRepository.countByRole(role)).thenReturn(1L);
        }

        TenantStatisticsResponse result = tenantService.getTenantStatistics();

        assertEquals(4L, result.getTotalTenants());
        assertEquals(3L, result.getActiveTenants());
        assertEquals(1L, result.getInactiveTenants());
        assertEquals(20L, result.getTotalUsers());
        assertEquals(Role.values().length, result.getUsersByRole().size());
    }

    @Test
    void shouldReturnActiveTenantsOnly() {
        Tenant tenant = Tenant.builder().id(1L).slug("active").build();
        TenantResponse response = TenantResponse.builder().id(1L).slug("active").build();

        when(tenantRepository.findByActifTrue()).thenReturn(List.of(tenant));
        when(tenantMapper.toResponse(tenant)).thenReturn(response);

        List<TenantResponse> result = tenantService.findAllActive();

        assertEquals(1, result.size());
        assertEquals("active", result.get(0).getSlug());
    }

    @Test
    void shouldThrowWhenTenantIsNotFoundById() {
        when(tenantRepository.findById(77L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> tenantService.findById(77L));
    }
}
