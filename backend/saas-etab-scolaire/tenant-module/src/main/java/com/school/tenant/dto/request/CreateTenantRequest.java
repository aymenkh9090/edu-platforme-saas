package com.school.tenant.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTenantRequest {

    @NotBlank
    @Size(min = 2, max = 150)
    private String nom;

    @NotBlank
    @Size(min = 3, max = 120)
    private String slug;

    @NotBlank
    @Email
    @Size(max = 150)
    private String adminEmail;

    @NotBlank
    @Size(min = 8, max = 100)
    private String adminPassword;

    @Size(max = 500)
    private String logoUrl;
}
