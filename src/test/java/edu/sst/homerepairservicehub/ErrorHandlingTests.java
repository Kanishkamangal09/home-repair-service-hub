package edu.sst.homerepairservicehub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks that every kind of failure comes back as the same ErrorResponse JSON:
 * { "status", "message", "path", "errors" }.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ErrorHandlingTests {

    private static final String SAM = """
            {"name":"Sam Patel","email":"sam@example.test",
             "description":"Customer in North District","tags":["north-district"]}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void missingProfileIs404WithErrorBody() throws Exception {
        mockMvc.perform(get("/api/profiles/{id}", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Customer profile with id 999 not found"))
                .andExpect(jsonPath("$.path").value("/api/profiles/999"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void missingListingIs404WithErrorBody() throws Exception {
        mockMvc.perform(get("/api/listings/{id}", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Repair request with id 999 not found"))
                .andExpect(jsonPath("$.path").value("/api/listings/999"));
    }

    @Test
    void unknownOwnerIs404() throws Exception {
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Customer profile with id 999 not found"));
    }

    @Test
    void duplicateEmailIs409AndLeavesDataUnchanged() throws Exception {
        mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(SAM))
                .andExpect(status().isCreated());
        String riya = mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Riya Shah","email":"riya@example.test",
                         "description":"Customer in South District","tags":["south-district"]}
                        """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long riyaId = Long.parseLong(riya.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(put("/api/profiles/{id}", riyaId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Riya S.","email":"SAM@example.test",
                         "description":"Customer in South District","tags":[]}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Email SAM@example.test is already used by another profile"))
                .andExpect(jsonPath("$.errors.email").value("is already used by another profile"));

        // The failed PUT changed nothing.
        mockMvc.perform(get("/api/profiles/{id}", riyaId))
                .andExpect(jsonPath("$.name").value("Riya Shah"))
                .andExpect(jsonPath("$.email").value("riya@example.test"))
                .andExpect(jsonPath("$.tags[0]").value("south-district"));
    }

    @Test
    void bodyValidationErrorsListEachField() throws Exception {
        mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"not-an-email","description":"Customer in North District","tags":[" "]}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors['tags[0]']").exists());
    }

    @Test
    void malformedJsonIs400WithNoFieldErrors() throws Exception {
        mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("{\"name\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void wrongTypeInsideBodyNamesTheField() throws Exception {
        mockMvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base",
                         "tags":["plumbing"],"customerId":"abc"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists());
    }

    @Test
    void wrongPathVariableTypeIs400() throws Exception {
        mockMvc.perform(get("/api/profiles/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("must be a whole number"));
    }

    @Test
    void missingRequiredQueryParameterIs400() throws Exception {
        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").value("is required"));
    }

    @Test
    void blankTagIs400() throws Exception {
        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());
    }

    @Test
    void wrongHttpMethodKeeps405() throws Exception {
        mockMvc.perform(delete("/api/profiles/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("GET")))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.path").value("/api/profiles/1"));
    }

    @Test
    void wrongContentTypeKeeps415() throws Exception {
        mockMvc.perform(post("/api/profiles").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void unknownUrlKeeps404() throws Exception {
        mockMvc.perform(get("/api/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void patchOnMissingListingIs404() throws Exception {
        mockMvc.perform(patch("/api/listings/{id}", 999).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"New title\"}"))
                .andExpect(status().isNotFound());
    }
}
