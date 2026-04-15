package com.school.tenant.service;

import com.school.tenant.dto.request.CreateUserRequest;
import com.school.tenant.dto.response.UserResponse;
import java.util.List;

public interface UserService {

    UserResponse createUser(CreateUserRequest request);

    UserResponse findById(Long userId);

    List<UserResponse> findByTenantId(Long tenantId);

    void deactivateUser(Long tenantId, Long userId);
}
