package com.ecommerce.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Login credentials")
public class LoginRequest {

    @NotBlank @Email
    @Schema(description = "Registered email", example = "john@example.com")
    private String email;

    @NotBlank
    @Schema(description = "Account password", example = "pass1234")
    private String password;
}
