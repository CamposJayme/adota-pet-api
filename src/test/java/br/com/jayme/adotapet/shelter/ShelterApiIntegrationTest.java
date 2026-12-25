package br.com.jayme.adotapet.shelter;

import br.com.jayme.adotapet.TestcontainersConfiguration;
import br.com.jayme.adotapet.pet.Pet;
import br.com.jayme.adotapet.pet.PetRepository;
import br.com.jayme.adotapet.pet.Species;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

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
class ShelterApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ShelterRepository repository;

    @Autowired
    private PetRepository petRepository;

    @BeforeEach
    void cleanDatabase() {
        petRepository.deleteAll();
        repository.deleteAll();
    }

    @Test
    void shouldCreateShelter() throws Exception {
        mockMvc.perform(post("/api/v1/shelters")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                       {"name": "ShelterCreate", "email": "shelteremail@email.com", "phone": "33334444778", "city": "São Paulo", "state": "SP"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/shelters/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("PENDING"));

        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void shouldPersistUpdate() throws Exception {
        Shelter saved = repository.save(new Shelter("ShelterUpdate", "shelterup@gmail.com", "1234567891012", "São Paulo", "SP"));

        mockMvc.perform(put("/api/v1/shelters/{id}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"name": "ShelterEdit", "email": "emailedit@email.com", "phone": "55552222247", "city": "Rio de Janeiro", "state": "RJ"}
                        """))
                .andExpect(status().isOk());

        Shelter found = repository.findById(saved.getId()).orElseThrow();
        assertThat(found.getName()).isEqualTo("ShelterEdit");
        assertThat(found.getEmail()).isEqualTo("emailedit@email.com");
        assertThat(found.getPhone()).isEqualTo("55552222247");
        assertThat(found.getCity()).isEqualTo("Rio de Janeiro");
        assertThat(found.getState()).isEqualTo("RJ");
    }

    @Test
    void shouldDeleteShelter() throws Exception {
        Shelter saved = repository.save(new Shelter("ShelterDelete", "shelterdelete@email.com", "1234567891012", "São Paulo", "SP"));

        mockMvc.perform(delete("/api/v1/shelters/{id}", saved.getId()))
                .andExpect(status().isNoContent());

        assertThat(repository.existsById(saved.getId())).isFalse();
    }

    @Test
    void shouldLimitPageSize() throws Exception {
        mockMvc.perform(get("/api/v1/shelters").param("size", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(50));
    }

    @Test
    void shouldReturn409WhenCreatingWithDuplicateEmail() throws Exception {
        repository.save(new Shelter("First", "same@email.com", "1234567891012", "São Paulo", "SP"));

        mockMvc.perform(post("/api/v1/shelters")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                {"name": "Second", "email": "same@email.com", "phone": "33334444778", "city": "São Paulo", "state": "SP"} 
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe um abrigo com este e-mail."));

        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void shouldReturn409WhenUpdatingToDuplicatedEmail() throws Exception {
        repository.save(new Shelter("First", "first@email.com", "1234567891012", "São Paulo", "SP"));
        Shelter second = repository.save(new Shelter("Second", "second@email.com", "1234567891012", "São Paulo", "SP"));

        mockMvc.perform(put("/api/v1/shelters/{id}", second.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                {"name": "Second", "email": "first@email.com", "phone": "33334444778", "city": "São Paulo", "state": "SP"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe um abrigo com este e-mail."));

        Shelter found = repository.findById(second.getId()).orElseThrow();
        assertThat(found.getEmail()).isEqualTo("second@email.com");
    }

    @Test
    void shouldReturn400WhenSortFieldDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/v1/shelters").param("sort", "banana"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Campo de ordenação inválido: banana"));
    }

    @Test
    void shouldReturn409WhenDeletingShelterWithPets() throws Exception {
        Shelter saved = repository.save(new Shelter("WithPets", "withpets@email.com", "1234567891012", "São Paulo", "SP"));
        petRepository.save(new Pet("Thor", Species.DOG, null, null, saved));

        mockMvc.perform(delete("/api/v1/shelters/{id}", saved.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Não é possível excluir um abrigo que possui pets."));

        assertThat(repository.existsById(saved.getId())).isTrue();
        assertThat(petRepository.count()).isEqualTo(1);
    }
}
