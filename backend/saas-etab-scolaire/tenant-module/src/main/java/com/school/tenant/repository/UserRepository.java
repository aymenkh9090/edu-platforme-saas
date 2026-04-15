package com.school.tenant.repository;

import com.school.tenant.entity.Role;
import com.school.tenant.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailAndTenantId(String email, Long tenantId);

    List<User> findByTenantId(Long tenantId);

    List<User> findByTenantIdAndActifTrue(Long tenantId);

    long countByTenantId(Long tenantId);

    long countByTenantIdAndRole(Long tenantId, Role role);

    long countByRole(Role role);

    Optional<User> findByIdAndTenantId(Long userId, Long tenantId);
}
