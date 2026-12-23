package br.com.jayme.adotapet.shelter;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShelterRequest(
        @NotBlank(message = "Campo obrigatório.")
        @Size(max = 120, message = "Deve conter no máximo {max} caracteres.")
        String name,

        @NotBlank(message = "Campo obrigatório.")
        @Email(message = "E-mail inválido.")
        @Size(max = 254, message = "Deve conter no máximo {max} caracteres.")
        String email,

        @NotBlank(message = "Campo obrigatório.")
        @Pattern(regexp = "[0-9]{10,13}", message = "Deve conter apenas números (10 a 13 dígitos).")
        String phone,

        @NotBlank(message = "Campo obrigatório.")
        @Size(max = 100, message = "Deve conter no máximo {max} caracteres.")
        String city,

        @NotBlank(message = "Campo obrigatório.")
        @Pattern(regexp = "[A-Z]{2}", message = "Deve conter apenas duas letras maiúsculas.")
        String state
) {
}
