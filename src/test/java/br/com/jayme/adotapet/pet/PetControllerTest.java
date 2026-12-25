package br.com.jayme.adotapet.pet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PetController.class)
class PetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PetService service;

    @Test
    void shouldReturn404WhenPetDoesNotExist() throws Exception {
        when(service.findById(99L)).thenThrow(new PetNotFoundException(99L));

        mockMvc.perform(get("/api/v1/pets/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Pet não encontrado: 99"));
    }

    @Test
    void shouldReturn400WhenRequiredFieldsAreMissing() throws Exception {
        mockMvc.perform(post("/api/v1/pets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("name", "species", "shelterId")));

        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn400WhenBirthDateIsInTheFuture() throws Exception {
        mockMvc.perform(post("/api/v1/pets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Thor", "species": "DOG", "birthDate": "%s", "shelterId": 1}
                                """.formatted(LocalDate.now().plusDays(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("birthDate"))
                .andExpect(jsonPath("$.errors[0].message").value("Não pode ser uma data futura."));

        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn404WhenUpdatingPetThatDoesNotExist() throws Exception {
        when(service.update(eq(99L), any())).thenThrow(new PetNotFoundException(99L));

        mockMvc.perform(put("/api/v1/pets/{id}", 99L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Thor", "species": "DOG"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Pet não encontrado: 99"));
    }

    @Test
    void shouldReturn404WhenDeletingPetThatDoesNotExist() throws Exception {
        doThrow(new PetNotFoundException(99L)).when(service).delete(99L);

        mockMvc.perform(delete("/api/v1/pets/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Pet não encontrado: 99"));
    }

    @Test
    void shouldReturn400WhenSpeciesInBodyIsInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/pets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"name": "Thor", "species": "BIRD", "shelterId": 1}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("species"))
                .andExpect(jsonPath("$.errors[0].message").value("Valor inválido."));

        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn400WhenBodyIsMalFormed() throws Exception {
        mockMvc.perform(post("/api/v1/pets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Corpo da requisição inválido."));

        verifyNoInteractions(service);
    }
}
