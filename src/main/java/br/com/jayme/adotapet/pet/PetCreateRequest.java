package br.com.jayme.adotapet.pet;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PetCreateRequest(
        @NotBlank(message = "Campo obrigatório.")
        @Size(max = 80, message = "Deve conter no máximo {max} caracteres.")
        String name,

        @NotNull(message = "Campo obrigatório.")
        Species species,

        @PastOrPresent(message = "Não pode ser uma data futura.")
        LocalDate birthDate,

        @Size(max = 1000, message = "Deve conter no máximo {max} caracteres.")
        String description,

        @NotNull(message = "Campo obrigatório.")
        Long shelterId
) {
}
