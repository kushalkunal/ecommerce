package com.ecommerce.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "New user registration request")
public class RegisterRequest {

    @NotBlank @Email
    @Schema(description = "User email address", example = "john@example.com")
    private String email;

    @NotBlank @Size(min = 8, message = "Password must be at least 8 characters")
    @Schema(description = "Password — minimum 8 characters", example = "pass1234")
    private String password;

    @NotBlank
    @Schema(description = "First name", example = "John")
    private String firstName;

    @NotBlank
    @Schema(description = "Last name", example = "Doe")
    private String lastName;
}
