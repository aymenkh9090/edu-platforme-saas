package com.school.tenant.dto.stats;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantStatisticsResponse {

    private Long totalTenants;
    private Long activeTenants;
    private Long inactiveTenants;
    private Long totalUsers;
    private Map<String, Long> usersByRole;
}
