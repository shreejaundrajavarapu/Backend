package com.reloop.dto;

import com.reloop.entity.Role;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserRegistrationRequest {

    @NotBlank
    private String name;

    @Email
    @NotBlank
    private String email;
    
    @NotBlank
    @Pattern(regexp = "\\d{6}", message = "OTP must be 6 digits")
    private String otp;

    @NotBlank
    @Size(min = 8)
    private String password;

    @NotNull
    private Role role;

    private String organizationName;
    private String businessType;
    private String serviceArea;
    private String gstin;
}