package br.com.jayme.adotapet.pet;

import br.com.jayme.adotapet.shelter.Shelter;

import java.time.Instant;
import java.time.LocalDate;

public record PetResponse(
        Long id,
        String name,
        Species species,
        PetStatus status,
        LocalDate birthDate,
        PetAge age,
        String description,
        ShelterSummary shelter,
        Instant createdAt
) {

    public static PetResponse from(Pet pet) {
        return new PetResponse(
                pet.getId(),
                pet.getName(),
                pet.getSpecies(),
                pet.getStatus(),
                pet.getBirthDate(),
                PetAge.between(pet.getBirthDate(), LocalDate.now()),
                pet.getDescription(),
                ShelterSummary.from(pet.getShelter()),
                pet.getCreatedAt()
        );
    }

    public record ShelterSummary(Long id, String name, String city, String state) {
        public static ShelterSummary from(Shelter shelter) {
            return new ShelterSummary(
                    shelter.getId(),
                    shelter.getName(),
                    shelter.getCity(),
                    shelter.getState()
            );
        }
    }

}
