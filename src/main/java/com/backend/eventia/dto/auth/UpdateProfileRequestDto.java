package com.backend.eventia.dto.auth;

import jakarta.validation.constraints.Pattern;

// Campos editables del perfil. La contraseña actual se exige para cambiar la contraseña.
// El email y el DNI no son editables: identifican la cuenta y la identidad del usuario.
public record UpdateProfileRequestDto(
        String firstName,
        String lastName,
        @Pattern(regexp = "^(9\\d{8})?$", message = "El celular debe tener 9 dígitos y comenzar con 9")
        String cellphone,
        String currentPassword,
        String newPassword
) {
}
