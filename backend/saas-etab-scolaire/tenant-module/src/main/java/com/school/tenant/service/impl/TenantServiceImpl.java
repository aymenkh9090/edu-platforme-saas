package com.school.tenant.service.impl;

import com.school.tenant.dto.request.CreateTenantRequest;
import com.school.tenant.dto.response.TenantResponse;
import com.school.tenant.dto.stats.TenantStatisticsResponse;
import com.school.tenant.entity.Role;
import com.school.tenant.entity.Tenant;
import com.school.tenant.entity.User;
import com.school.tenant.exception.DuplicateSlugException;
import com.school.tenant.exception.BusinessException;
import com.school.tenant.exception.ResourceNotFoundException;
import com.school.tenant.mapper.TenantMapper;
import com.school.tenant.repository.TenantRepository;
import com.school.tenant.repository.UserRepository;
import com.school.tenant.service.TenantService;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TenantServiceImpl implements TenantService {

    private static final Logger log = LoggerFactory.getLogger(TenantServiceImpl.class);

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TenantMapper tenantMapper;

    @Override
    @Transactional
    public TenantResponse createTenantWithAdmin(CreateTenantRequest request) {
        log.info("Debut creation tenant avec slug : {}", request.getSlug());
        String normalizedSlug = normalizeSlug(request.getSlug());
        if (tenantRepository.existsBySlug(normalizedSlug)) {
            log.warn("Tentative creation slug duplique : {}", normalizedSlug);
            throw new DuplicateSlugException(normalizedSlug);
        }

        String normalizedAdminEmail = normalizeEmail(request.getAdminEmail());
        Tenant tenant = tenantMapper.toEntity(request);
        tenant.setNom(request.getNom().trim());
        tenant.setSlug(normalizedSlug);
        tenant.setDbSchema(buildSchemaName(normalizedSlug));
        tenant.setLogoUrl(normalizeLogoUrl(request.getLogoUrl()));
        tenant.setActif(Boolean.TRUE);
        tenant = tenantRepository.save(tenant);
        log.info("Tenant cree avec ID : {}", tenant.getId());

        if (userRepository.findByEmailAndTenantId(normalizedAdminEmail, tenant.getId()).isPresent()) {
            log.warn("Tentative creation user duplique email={} tenantId={}", normalizedAdminEmail, tenant.getId());
            throw new BusinessException("Un utilisateur avec cet email existe deja pour ce tenant");
        }

        userRepository.save(User.builder()
                .nom("Administrateur")
                .email(normalizedAdminEmail)
                .password(passwordEncoder.encode(request.getAdminPassword()))
                .tenantId(tenant.getId())
                .role(Role.ADMIN_ETAB)
                .actif(Boolean.TRUE)
                .build());
        log.info("Admin cree pour tenant {} : {}", tenant.getSlug(), normalizedAdminEmail);

        return tenantMapper.toResponse(tenant);
    }

    @Override
    @Transactional
    public void enableTenant(Long tenantId) {
        Tenant tenant = getTenantEntity(tenantId);
        tenant.setActif(Boolean.TRUE);
        log.info("Activation du tenant id={} slug={}", tenant.getId(), tenant.getSlug());
        tenantRepository.save(tenant);
    }

    @Override
    @Transactional
    public void disableTenant(Long tenantId) {
        Tenant tenant = getTenantEntity(tenantId);
        tenant.setActif(Boolean.FALSE);
        log.info("Desactivation du tenant id={} slug={}", tenant.getId(), tenant.getSlug());
        tenantRepository.save(tenant);
    }

    @Override
    public TenantStatisticsResponse getTenantStatistics() {
        long totalTenants = tenantRepository.count();
        long activeTenants = tenantRepository.countByActif(Boolean.TRUE);
        long totalUsers = userRepository.count();

        return TenantStatisticsResponse.builder()
                .totalTenants(totalTenants)
                .activeTenants(activeTenants)
                .inactiveTenants(totalTenants - activeTenants)
                .totalUsers(totalUsers)
                .usersByRole(buildGlobalUsersByRole())
                .build();
    }

    @Override
    public TenantStatisticsResponse getTenantDetailsStatistics(Long tenantId) {
        Tenant tenant = getTenantEntity(tenantId);
        long totalUsers = userRepository.countByTenantId(tenantId);
        long activeTenants = Boolean.TRUE.equals(tenant.getActif()) ? 1L : 0L;

        return TenantStatisticsResponse.builder()
                .totalTenants(1L)
                .activeTenants(activeTenants)
                .inactiveTenants(activeTenants == 1L ? 0L : 1L)
                .totalUsers(totalUsers)
                .usersByRole(buildTenantUsersByRole(tenantId))
                .build();
    }

    @Override
    public TenantResponse findBySlug(String slug) {
        return tenantMapper.toResponse(tenantRepository.findBySlug(normalizeSlug(slug))
                .orElseThrow(() -> new ResourceNotFoundException("Tenant introuvable pour le slug: " + slug)));
    }

    @Override
    public TenantResponse findById(Long id) {
        return tenantMapper.toResponse(getTenantEntity(id));
    }

    @Override
    public List<TenantResponse> findAllActive() {
        return tenantRepository.findByActifTrue().stream()
                .map(tenantMapper::toResponse)
                .toList();
    }

    private Tenant getTenantEntity(Long tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant introuvable pour l'id: " + tenantId));
    }

    private Map<String, Long> buildGlobalUsersByRole() {
        Map<String, Long> usersByRole = new LinkedHashMap<>();
        Arrays.stream(Role.values())
                .forEach(role -> usersByRole.put(role.name(), userRepository.countByRole(role)));
        return usersByRole;
    }

    private Map<String, Long> buildTenantUsersByRole(Long tenantId) {
        Map<String, Long> usersByRole = new LinkedHashMap<>();
        Arrays.stream(Role.values())
                .forEach(role -> usersByRole.put(role.name(), userRepository.countByTenantIdAndRole(tenantId, role)));
        return usersByRole;
    }

    private String normalizeSlug(String slug) {
        return slug == null ? null : slug.trim().toLowerCase();
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    private String buildSchemaName(String slug) {
        return "tenant_" + slug.replace('-', '_');
    }

    private String normalizeLogoUrl(String logoUrl) {
        return logoUrl == null || logoUrl.isBlank() ? null : logoUrl.trim();
    }
}
