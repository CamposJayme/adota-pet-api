package br.com.jayme.adotapet.shelter;

import java.time.Instant;

public record ShelterResponse(
        Long id,
        String name,
        String email,
        String phone,
        String city,
        String state,
        ShelterStatus status,
        Instant createdAt
) {
    public static ShelterResponse from(Shelter shelter) {
        return new ShelterResponse(
                shelter.getId(),
                shelter.getName(),
                shelter.getEmail(),
                shelter.getPhone(),
                shelter.getCity(),
                shelter.getState(),
                shelter.getStatus(),
                shelter.getCreatedAt()
        );
    }
}
