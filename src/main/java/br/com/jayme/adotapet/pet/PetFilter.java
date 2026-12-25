package br.com.jayme.adotapet.pet;

public record PetFilter(
        Species species,
        PetStatus status,
        Long shelterId,
        String city,
        String state
) {
}
