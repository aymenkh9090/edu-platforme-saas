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
import com.school.tenant.service.UserService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        Long tenantId = request.getTenantId();
        ensureTenantExists(tenantId);
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.findByEmailAndTenantId(normalizedEmail, tenantId).isPresent()) {
            throw new BusinessException("Un utilisateur avec cet email existe deja pour le tenant " + tenantId);
        }

        Role role = request.getRole();
        validateManagedRole(role);
        User savedUser = userRepository.save(User.builder()
                .nom(request.getNom().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.getPassword()))
                .tenantId(tenantId)
                .role(role)
                .actif(Boolean.TRUE)
                .build());
        log.info("Creation user reussie email={} tenantId={} role={}", normalizedEmail, tenantId, role);
        return userMapper.toResponse(savedUser);
    }

    @Override
    public UserResponse findById(Long userId) {
        return userMapper.toResponse(userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable pour l'id: " + userId)));
    }

    @Override
    public List<UserResponse> findByTenantId(Long tenantId) {
        ensureTenantExists(tenantId);
        return userRepository.findByTenantIdAndActifTrue(tenantId).stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void deactivateUser(Long tenantId, Long userId) {
        User user = getTenantUser(tenantId, userId);
        user.setActif(Boolean.FALSE);
        userRepository.save(user);
        log.info("Desactivation userId={} tenantId={}", userId, tenantId);
    }

    private void ensureTenantExists(Long tenantId) {
        if (!tenantRepository.existsById(tenantId)) {
            throw new ResourceNotFoundException("Tenant introuvable pour l'id: " + tenantId);
        }
    }

    private void validateManagedRole(Role role) {
        if (role == null || role == Role.ADMIN_ETAB || role == Role.SUPER_ADMIN) {
            throw new BusinessException("Le role fourni n'est pas autorise pour une creation via ce service");
        }
    }

    private User getTenantUser(Long tenantId, Long userId) {
        ensureTenantExists(tenantId);
        return userRepository.findByIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Utilisateur introuvable pour l'id " + userId + " dans le tenant " + tenantId
                ));
    }
}
