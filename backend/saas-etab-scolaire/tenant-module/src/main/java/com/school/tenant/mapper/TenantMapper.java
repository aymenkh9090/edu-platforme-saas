package com.school.tenant.mapper;

import com.school.tenant.dto.request.CreateTenantRequest;
import com.school.tenant.dto.response.TenantResponse;
import com.school.tenant.entity.Tenant;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TenantMapper {

    TenantResponse toResponse(Tenant tenant);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dbSchema", ignore = true)
    @Mapping(target = "actif", ignore = true)
    @Mapping(target = "dateCreation", ignore = true)
    @Mapping(target = "dateModification", ignore = true)
    Tenant toEntity(CreateTenantRequest request);
}
