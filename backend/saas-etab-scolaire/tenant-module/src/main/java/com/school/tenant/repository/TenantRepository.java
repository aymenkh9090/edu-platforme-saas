package com.school.tenant.repository;

import com.school.tenant.entity.Tenant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TenantRepository extends JpaRepository<Tenant, Long> {

    Optional<Tenant> findBySlug(String slug);

    List<Tenant> findByActif(Boolean actif);

    List<Tenant> findByActifTrue();

    long countByActif(Boolean actif);

    boolean existsBySlug(String slug);
}
