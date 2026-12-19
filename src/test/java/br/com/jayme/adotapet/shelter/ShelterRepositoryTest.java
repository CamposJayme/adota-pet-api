package br.com.jayme.adotapet.shelter;

import br.com.jayme.adotapet.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class ShelterRepositoryTest {

    @Autowired
    private ShelterRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void shouldSaveAndFindShelter() {
        Shelter shelter = new Shelter("Patas Felizes", "contato@patas.org", "1199999000000", "São Paulo", "SP");
        Shelter saved = repository.saveAndFlush(shelter);
        entityManager.clear();

        Shelter found = repository.findById(saved.getId()).orElseThrow();

        assertThat(found.getEmail()).isEqualTo("contato@patas.org");
        assertThat(found.getStatus()).isEqualTo(ShelterStatus.PENDING);
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    void shouldRejectDuplicatedEmail() {
        Shelter first = new Shelter("first", "first@email.org", "117777700000", "São Paulo", "SP");
        Shelter second = new Shelter("second", "first@email.org", "118888800000", "São Paulo", "SP");

        repository.saveAndFlush(first);

        assertThatThrownBy(() -> repository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uk_shelter_email");
    }
}
