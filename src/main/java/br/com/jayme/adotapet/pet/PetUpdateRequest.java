package br.com.jayme.adotapet.pet;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record PetUpdateRequest(
        @NotBlank(message = "Campo obrigatório.")
        @Size(max = 80, message = "Deve conter no máximo {max} caracteres.")
        String name,

        @NotNull(message = "Campo obrigatório.")
        Species species,

        @PastOrPresent(message = "Não pode ser uma data futura.")
        LocalDate birthDate,

        @Size(max = 1000, message = "Deve conter no máximo {max} caracteres.")
        String description
) {
}
