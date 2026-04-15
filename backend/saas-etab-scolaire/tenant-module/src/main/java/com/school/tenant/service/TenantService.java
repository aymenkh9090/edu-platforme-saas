package com.school.tenant.service;

import com.school.tenant.dto.request.CreateTenantRequest;
import com.school.tenant.dto.response.TenantResponse;
import com.school.tenant.dto.stats.TenantStatisticsResponse;
import java.util.List;

public interface TenantService {

    TenantResponse createTenantWithAdmin(CreateTenantRequest request);

    void enableTenant(Long tenantId);

    void disableTenant(Long tenantId);

    TenantStatisticsResponse getTenantStatistics();

    TenantStatisticsResponse getTenantDetailsStatistics(Long tenantId);

    TenantResponse findBySlug(String slug);

    TenantResponse findById(Long id);

    List<TenantResponse> findAllActive();
}
