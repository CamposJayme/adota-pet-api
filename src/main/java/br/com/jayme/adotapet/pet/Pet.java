package br.com.jayme.adotapet.pet;

import br.com.jayme.adotapet.shelter.Shelter;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "pet")
public class Pet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Species species;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private PetStatus status;

    private LocalDate birthDate;

    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shelter_id", nullable = false)
    private Shelter shelter;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Pet() {}

    public Pet(String name, Species species, LocalDate birthDate, String description, Shelter shelter) {
        this.name = name;
        this.species = species;
        this.birthDate = birthDate;
        this.description = description;
        this.shelter = shelter;
        this.status = PetStatus.AVAILABLE;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Species getSpecies() {
        return species;
    }

    public PetStatus getStatus() {
        return status;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getDescription() {
        return description;
    }

    public Shelter getShelter() {
        return shelter;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Pet pet)) return false;
        return id != null && id.equals(pet.getId());
    }

    @Override
    public int hashCode() {
        return Pet.class.hashCode();
    }

    public void update(String name, Species species, LocalDate birthDate, String description) {
        this.name = name;
        this.species = species;
        this.birthDate = birthDate;
        this.description = description;
    }

}
