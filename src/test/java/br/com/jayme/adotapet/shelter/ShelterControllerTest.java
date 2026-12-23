package br.com.jayme.adotapet.shelter;

import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ShelterController.class)
class ShelterControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ShelterService service;

    @Test
    void shouldReturn404WhenShelterDoesNotExist() throws Exception {
        when(service.findById(99L)).thenThrow(new ShelterNotFoundException(99L));

        mockMvc.perform(get("/api/v1/shelters/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Abrigo não encontrado: 99"));
    }

    @Test
    void shouldReturn400WhenNameIsBlank() throws Exception {
        mockMvc.perform(post("/api/v1/shelters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "email": "shelter@email.com", "phone": "1234567890123", "city": "são paulo", "state": "SP"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));

        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn400WhenUpdatingWithInvalidState() throws Exception {
        mockMvc.perform(put("/api/v1/shelters/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "shelterEdit", "email": "shelter@email.com", "phone": "1234567890123", "city": "são paulo", "state": "S"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
