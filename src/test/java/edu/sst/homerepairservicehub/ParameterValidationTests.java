package edu.sst.homerepairservicehub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Path variables and query parameters: IDs must be positive, tag must be 1 to 40 characters after trimming.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ParameterValidationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void idsMustBePositive() throws Exception {
        mockMvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.id").exists());
        mockMvc.perform(get("/api/listings/-3"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        mockMvc.perform(get("/api/listings/by-owner/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());
        mockMvc.perform(patch("/api/profiles/0").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
    }

    @Test
    void invalidIdAndInvalidBodyAreReportedTogether() throws Exception {
        mockMvc.perform(put("/api/profiles/-1").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"S","email":"sam@example.test","description":"Customer in North District","tags":[]}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void tagMustBe1To40CharactersAfterTrimming() throws Exception {
        mockMvc.perform(get("/api/listings/search").param("tag", "t".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());
        mockMvc.perform(get("/api/profiles/search").param("tag", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());
        // 40 characters surrounded by spaces is fine once trimmed.
        mockMvc.perform(get("/api/profiles/search").param("tag", "  " + "t".repeat(40) + "  "))
                .andExpect(status().isOk());
    }

    @Test
    void tagIsTrimmedBeforeSearching() throws Exception {
        String sam = mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Sam Patel","email":"sam@example.test",
                         "description":"Customer in North District","tags":["north-district"]}
                        """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String samId = sam.replaceAll(".*\"id\":(\\d+).*", "$1");
        mockMvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base",
                         "tags":["plumbing"],"customerId":%s}
                        """.formatted(samId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/listings/search").param("tag", "  Plumbing  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Leaking kitchen tap"));
    }
}
