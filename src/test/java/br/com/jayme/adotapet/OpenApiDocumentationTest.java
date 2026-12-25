package br.com.jayme.adotapet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldDocumentSheltersAndPets() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Adota Pet API"))
                .andExpect(jsonPath("$.paths['/api/v1/shelters']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/pets']").exists());

    }

    @Test
    void shouldDocumentPetFiltersAndPaginationAsSeparateParameters() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/pets'].get.parameters[*].name", containsInAnyOrder(
                        "species", "status", "shelterId", "city", "state", "page", "size", "sort"
                )));
    }

    @Test
    void shouldDocumentCreatedAndErrorResponses() throws Exception {
        String responses = "$.paths['/api/v1/shelters'].post.responses";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(responses + "['201']").exists())
                .andExpect(jsonPath(responses + "['200']").doesNotExist())
                .andExpect(jsonPath(responses + "['400']").exists())
                .andExpect(jsonPath(responses + "['409'].content['application/problem+json']").exists());
    }

    @Test
    void shouldServeSwaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

}
