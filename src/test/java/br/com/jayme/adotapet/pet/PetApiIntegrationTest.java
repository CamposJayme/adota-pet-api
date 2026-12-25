package br.com.jayme.adotapet.pet;

import br.com.jayme.adotapet.TestcontainersConfiguration;
import br.com.jayme.adotapet.shelter.Shelter;
import br.com.jayme.adotapet.shelter.ShelterRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PetApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private ShelterRepository shelterRepository;

    private Shelter shelter;

    @BeforeEach
    void prepareDatabase() {
        petRepository.deleteAll();
        shelterRepository.deleteAll();
        shelter = shelterRepository.save(
                new Shelter("Patas Felizes", "contato@patas.org", "11999990000", "São Paulo", "SP"));
    }

    @Test
    void shouldCreatePetAsAvailableIgnoringStatusInRequest() throws Exception {
        mockMvc.perform(post("/api/v1/pets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Thor", "species": "DOG", "birthDate": "2024-03-10", "description": "Dócil", "shelterId": %d, "status": "ADOPTED"}
                                """.formatted(shelter.getId())))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/pets/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.age.years").isNumber())
                .andExpect(jsonPath("$.age.months").isNumber())
                .andExpect(jsonPath("$.shelter.name").value("Patas Felizes"));

        assertThat(petRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldReturn404WhenCreatingPetForNonexistentShelter() throws Exception {
        mockMvc.perform(post("/api/v1/pets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Thor", "species": "DOG", "shelterId": 999999}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Abrigo não encontrado: 999999"));

        assertThat(petRepository.count()).isZero();
    }

    @Test
    void shouldFindPetWithShelterAndWithoutAge() throws Exception {
        Pet saved = petRepository.save(new Pet("Mia", Species.CAT, null, null, shelter));

        mockMvc.perform(get("/api/v1/pets/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mia"))
                .andExpect(jsonPath("$.age").isEmpty())
                .andExpect(jsonPath("$.shelter.name").value("Patas Felizes"))
                .andExpect(jsonPath("$.shelter.city").value("São Paulo"))
                .andExpect(jsonPath("$.shelter.state").value("SP"));
    }

    @Test
    void shouldPersistUpdateWithoutChangingShelter() throws Exception {
        Pet saved = petRepository.save(
                new Pet("Thor", Species.DOG, LocalDate.of(2024, 3, 10), "Dócil", shelter));

        mockMvc.perform(put("/api/v1/pets/{id}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Mia", "species": "CAT", "birthDate": "2025-01-20", "description": "Calma", "shelterId": 999999}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shelter.id").value(shelter.getId()));

        Pet found = petRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getName()).isEqualTo("Mia");
        assertThat(found.getSpecies()).isEqualTo(Species.CAT);
        assertThat(found.getBirthDate()).isEqualTo(LocalDate.of(2025, 1, 20));
        assertThat(found.getDescription()).isEqualTo("Calma");
    }

    @Test
    void shouldDeletePet() throws Exception {
        Pet saved = petRepository.save(new Pet("Thor", Species.DOG, null, null, shelter));

        mockMvc.perform(delete("/api/v1/pets/{id}", saved.getId()))
                .andExpect(status().isNoContent());

        assertThat(petRepository.existsById(saved.getId())).isFalse();
    }

    @Test
    void shouldLimitPageSize() throws Exception {
        mockMvc.perform(get("/api/v1/pets").param("size", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(50));
    }

    @Test
    void shouldReturn400WhenSortFieldDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/v1/pets").param("sort", "banana"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Campo de ordenação inválido: banana"));
    }

    @Test
    void shouldListAllPetsWithoutFilters() throws Exception {
        savePetsInTwoShelters();

        mockMvc.perform(get("/api/v1/pets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(3));
    }

    @ParameterizedTest
    @CsvSource({
          "species, DOG, 2",
          "status, AVAILABLE, 3",
          "status, ADOPTED, 0",
          "city, Curitiba, 1",
          "state, SP, 2"
    })
    void shouldFilterPets(String param, String value, int expected) throws Exception {
        savePetsInTwoShelters();

        mockMvc.perform(get("/api/v1/pets").param(param, value))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(expected));
    }

    @Test
    void shouldCombineFilters() throws Exception {
        savePetsInTwoShelters();

        mockMvc.perform(get("/api/v1/pets")
                        .param("shelterId", shelter.getId().toString())
                        .param("species", "DOG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Thor"));
    }

    @Test
    void shouldReturn400WhenFilterValueIsInvalid() throws Exception {
        mockMvc.perform(get("/api/v1/pets").param("species", "BIRD"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("species"))
                .andExpect(jsonPath("$.errors[0].message").value("Valor inválido."));
    }

    @Test
    void shouldListPetsFromSeveralSheltersWithSingleQuery() throws Exception {
        savePetsInTwoShelters();
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        mockMvc.perform(get("/api/v1/pets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].shelter.name").value("Patas Felizes"))
                .andExpect(jsonPath("$.content[2].shelter.name").value("Focinho Amigo"));

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    private void savePetsInTwoShelters() {
        Shelter other = shelterRepository.save(
                new Shelter("Focinho Amigo", "contato@focinho.org", "41999990000", "Curitiba", "PR")
        );
        petRepository.save(new Pet("Thor", Species.DOG, null, null, shelter));
        petRepository.save(new Pet("Mia", Species.CAT, null, null, shelter));
        petRepository.save(new Pet("Rex", Species.DOG, null, null, other));
    }
}
