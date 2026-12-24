package br.com.jayme.adotapet.pet;

import br.com.jayme.adotapet.TestcontainersConfiguration;
import br.com.jayme.adotapet.shelter.Shelter;
import br.com.jayme.adotapet.shelter.ShelterRepository;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class PetRepositoryTest {

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private ShelterRepository shelterRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void shouldSaveAndFindPet() {
        Shelter shelter = saveShelter();
        Pet saved = petRepository.saveAndFlush(newPet(shelter));
        entityManager.clear();

        Pet found = petRepository.findById(saved.getId()).orElseThrow();

        assertThat(found.getName()).isEqualTo("Thor");
        assertThat(found.getSpecies()).isEqualTo(Species.DOG);
        assertThat(found.getStatus()).isEqualTo(PetStatus.AVAILABLE);
        assertThat(found.getBirthDate()).isEqualTo(LocalDate.of(2024, 3, 10));
        assertThat(found.getDescription()).isEqualTo("Dócil e brincalhão");
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    void shouldLoadShelterLazily() {
        Shelter shelter = saveShelter();
        Pet saved = petRepository.saveAndFlush(newPet(shelter));
        entityManager.clear();

        Pet found = petRepository.findById(saved.getId()).orElseThrow();

        assertThat(Hibernate.isInitialized(found.getShelter())).isFalse();
        assertThat(found.getShelter().getName()).isEqualTo("Patas Felizes");
        assertThat(Hibernate.isInitialized(found.getShelter())).isTrue();
    }

    @Test
    void shouldRejectPetWithNonexistentShelter() {
        Shelter nonexistent = shelterRepository.getReferenceById(999_999L);
        Pet pet = newPet(nonexistent);

        assertThatThrownBy(() -> petRepository.saveAndFlush(pet))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_pet_shelter");
    }

    @ParameterizedTest
    @EnumSource(PetStatus.class)
    void shouldAcceptEveryStatus(PetStatus status) {
        Shelter shelter = saveShelter();
        Pet saved = petRepository.saveAndFlush(newPet(shelter));

        entityManager.getEntityManager()
                .createNativeQuery("UPDATE pet SET status = :status WHERE id = :id")
                .setParameter("status", status.name())
                .setParameter("id", saved.getId())
                .executeUpdate();
        entityManager.clear();

        Pet found = petRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getStatus()).isEqualTo(status);
    }

    private Shelter saveShelter() {
        return shelterRepository.saveAndFlush(
                new Shelter("Patas Felizes", "contato@patas.org", "11999990000", "São Paulo", "SP"));
    }

    private Pet newPet(Shelter shelter) {
        return new Pet("Thor", Species.DOG, LocalDate.of(2024, 3, 10), "Dócil e brincalhão", shelter);
    }
}
