package edu.sst.homerepairservicehub;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Field rules for the request DTOs: lengths after trimming, tag limits, owner ID,
 * and the PATCH rules (omitted = unchanged, explicit null = 400, [] clears tags, {} is a no-op).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ValidationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private long samId;
    private long tapId;

    @BeforeEach
    void createSampleData() throws Exception {
        samId = idOf(postJson("/api/profiles", """
                {"name":"Sam Patel","email":"sam@example.test",
                 "description":"Customer in North District","tags":["north-district"]}
                """).andExpect(status().isCreated()));
        tapId = idOf(postJson("/api/listings", """
                {"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base",
                 "tags":["plumbing"],"customerId":%d}
                """.formatted(samId)).andExpect(status().isCreated()));
    }

    // ---------- trimming and lengths ----------

    @Test
    void textIsTrimmedBeforeSaving() throws Exception {
        postJson("/api/profiles", """
                {"name":"  Riya Shah  ","email":" riya@example.test ",
                 "description":"  Customer in South District  ","tags":["  south-district  "]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Riya Shah"))
                .andExpect(jsonPath("$.email").value("riya@example.test"))
                .andExpect(jsonPath("$.description").value("Customer in South District"))
                .andExpect(jsonPath("$.tags[0]").value("south-district"));
    }

    @Test
    void nameMustBe2To100CharactersAfterTrimming() throws Exception {
        postJson("/api/profiles", profile("  A  ", "a@example.test", "Customer in North District"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
        postJson("/api/profiles", profile("A".repeat(101), "a@example.test", "Customer in North District"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
        postJson("/api/profiles", profile("   ", "a@example.test", "Customer in North District"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
        // Exactly 2 and exactly 100 are fine.
        postJson("/api/profiles", profile("Al", "al@example.test", "Customer in North District"))
                .andExpect(status().isCreated());
        postJson("/api/profiles", profile("B".repeat(100), "b@example.test", "Customer in North District"))
                .andExpect(status().isCreated());
    }

    @Test
    void descriptionMustBe5To1000CharactersAfterTrimming() throws Exception {
        postJson("/api/profiles", profile("Riya Shah", "riya@example.test", "  Abcd  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").exists());
        postJson("/api/profiles", profile("Riya Shah", "riya@example.test", "x".repeat(1001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").exists());
        postJson("/api/profiles", profile("Riya Shah", "riya@example.test", "x".repeat(1000)))
                .andExpect(status().isCreated());
    }

    @Test
    void emailMustBeValidAndAtMost254Characters() throws Exception {
        postJson("/api/profiles", profile("Riya Shah", "riya-at-example.test", "Customer in South District"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
        String tooLong = "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(63) + ".test";
        postJson("/api/profiles", profile("Riya Shah", tooLong, "Customer in South District"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
        postJson("/api/profiles", """
                {"name":"Riya Shah","description":"Customer in South District","tags":[]}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void tagsAreRequiredAndLimitedTo10TagsOf40Characters() throws Exception {
        postJson("/api/profiles", """
                {"name":"Riya Shah","email":"riya@example.test","description":"Customer in South District"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").exists());
        postJson("/api/profiles", """
                {"name":"Riya Shah","email":"riya@example.test","description":"Customer in South District",
                 "tags":["a","b","c","d","e","f","g","h","i","j","k"]}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").exists());
        postJson("/api/profiles", """
                {"name":"Riya Shah","email":"riya@example.test","description":"Customer in South District",
                 "tags":["%s"]}
                """.formatted("t".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['tags[0]']").exists());
        postJson("/api/listings", """
                {"title":"Broken fence","description":"Two panels are down","tags":["carpentry", null],"customerId":%d}
                """.formatted(samId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['tags[1]']").exists());
        // Ten tags of 40 characters each are fine, and so is an empty list.
        postJson("/api/profiles", """
                {"name":"Riya Shah","email":"riya@example.test","description":"Customer in South District",
                 "tags":["a","b","c","d","e","f","g","h","i","%s"]}
                """.formatted("t".repeat(40)))
                .andExpect(status().isCreated());
        postJson("/api/listings", """
                {"title":"Broken fence","description":"Two panels are down","tags":[],"customerId":%d}
                """.formatted(samId))
                .andExpect(status().isCreated());
    }

    // ---------- owner ID ----------

    @Test
    void ownerIdIsRequiredAndPositive() throws Exception {
        postJson("/api/listings", listing("Broken fence", "Two panels are down", "null"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists());
        postJson("/api/listings", listing("Broken fence", "Two panels are down", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists());
        postJson("/api/listings", listing("Broken fence", "Two panels are down", "-4"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists());
        // Not a whole number: 1.5 or "1" are not silently converted.
        postJson("/api/listings", listing("Broken fence", "Two panels are down", "1.5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists());
        postJson("/api/listings", listing("Broken fence", "Two panels are down", "\"" + samId + "\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists());
        // A valid ID that does not exist is a 404.
        postJson("/api/listings", listing("Broken fence", "Two panels are down", "999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void putListingRequiresOwnerIdAndUsesCreateRules() throws Exception {
        mockMvc.perform(put("/api/listings/{id}", tapId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"]}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists());
        mockMvc.perform(put("/api/listings/{id}", tapId).contentType(MediaType.APPLICATION_JSON)
                        .content(listing("X", "Leak", String.valueOf(samId))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").exists());
        mockMvc.perform(put("/api/listings/{id}", tapId).contentType(MediaType.APPLICATION_JSON)
                        .content(listing("Leaking kitchen tap", "Kitchen tap leaks at the base", "999999")))
                .andExpect(status().isNotFound());
        // Nothing above changed the listing.
        mockMvc.perform(get("/api/listings/{id}", tapId))
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.customerId").value(samId));
    }

    @Test
    void putProfileUsesCreateRules() throws Exception {
        mockMvc.perform(put("/api/profiles/{id}", samId).contentType(MediaType.APPLICATION_JSON)
                        .content(profile("S", "not-an-email", "Hi")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.description").exists());
        mockMvc.perform(get("/api/profiles/{id}", samId)).andExpect(jsonPath("$.name").value("Sam Patel"));
    }

    // ---------- PATCH ----------

    @Test
    void emptyPatchIsANoOp() throws Exception {
        patchJson("/api/profiles/" + samId, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.tags[0]").value("north-district"));
        patchJson("/api/listings/" + tapId, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.customerId").value(samId));
    }

    @Test
    void patchWithEmptyListClearsTags() throws Exception {
        patchJson("/api/profiles/" + samId, "{\"tags\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags").isEmpty())
                .andExpect(jsonPath("$.name").value("Sam Patel"));
        patchJson("/api/listings/" + tapId, "{\"tags\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags").isEmpty());
    }

    @Test
    void patchRejectsExplicitNullForEveryField() throws Exception {
        patchJson("/api/profiles/" + samId, "{\"email\":null,\"description\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").value("must not be null"))
                .andExpect(jsonPath("$.errors.description").value("must not be null"));
        patchJson("/api/listings/" + tapId, "{\"title\":null,\"customerId\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").value("must not be null"))
                .andExpect(jsonPath("$.errors.customerId").value("must not be null"));
    }

    @Test
    void patchValidatesSuppliedFields() throws Exception {
        patchJson("/api/profiles/" + samId, "{\"name\":\"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
        patchJson("/api/profiles/" + samId, "{\"email\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
        patchJson("/api/listings/" + tapId, "{\"description\":\"Leak\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").exists());
        patchJson("/api/listings/" + tapId, "{\"customerId\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists());
        patchJson("/api/listings/" + tapId, "{\"tags\":[\"plumbing\",\" \"]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['tags[1]']").exists());
    }

    @Test
    void patchCanMoveListingToAnotherExistingOwner() throws Exception {
        long riyaId = idOf(postJson("/api/profiles", profile("Riya Shah", "riya@example.test", "Customer in South District"))
                .andExpect(status().isCreated()));

        patchJson("/api/listings/" + tapId, "{\"customerId\":" + riyaId + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(riyaId))
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"));
        patchJson("/api/listings/" + tapId, "{\"customerId\":999999}")
                .andExpect(status().isNotFound());
    }

    // ---------- helpers ----------

    private String profile(String name, String email, String description) {
        return """
                {"name":"%s","email":"%s","description":"%s","tags":[]}
                """.formatted(name, email, description);
    }

    private String listing(String title, String description, String customerIdJson) {
        return """
                {"title":"%s","description":"%s","tags":["plumbing"],"customerId":%s}
                """.formatted(title, description, customerIdJson);
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions patchJson(String path, String body) throws Exception {
        return mockMvc.perform(patch(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long idOf(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }
}
