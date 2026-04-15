package com.school.tenant.util;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;
import com.school.tenant.base.BaseEntity;

import java.util.List;
import java.util.Optional;

@NoRepositoryBean
public interface TenantAwareRepository<T extends BaseEntity, ID> extends JpaRepository<T, ID> {

    List<T> findAllByTenantId(String tenantId);

    Optional<T> findByIdAndTenantId(ID id, String tenantId);

    long countByTenantId(String tenantId);

    boolean existsByIdAndTenantId(ID id, String tenantId);
}
