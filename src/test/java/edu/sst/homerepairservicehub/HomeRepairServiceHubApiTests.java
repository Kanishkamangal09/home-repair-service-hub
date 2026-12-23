package edu.sst.homerepairservicehub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the verification checklist against the real controllers, services and JPA,
 * using an in-memory H2 database. Each test rolls back, so tests do not affect each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HomeRepairServiceHubApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ---------- the sample walkthrough ----------

    @Test
    void sampleWalkthrough() throws Exception {
        long samId = createSam();

        long tapId = createListing(samId, "Leaking kitchen tap", "Kitchen tap leaks at the base", "plumbing");

        // Find each record by its tag.
        mockMvc.perform(get("/api/profiles/search").param("tag", "north-district"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Sam Patel"));
        mockMvc.perform(get("/api/listings/search").param("tag", "plumbing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Leaking kitchen tap"));

        // Retrieve the listing through its owner.
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", samId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(tapId))
                .andExpect(jsonPath("$.content[0].customerId").value(samId));
    }

    // ---------- create, list, retrieve ----------

    @Test
    void createReturns201WithLocationAndDtoFields() throws Exception {
        mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(samJson()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/profiles/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.tags[0]").value("north-district"));
    }

    @Test
    void getResponsesContainOnlyDtoFields() throws Exception {
        long samId = createSam();
        long tapId = createListing(samId, "Leaking kitchen tap", "Kitchen tap leaks at the base", "plumbing");

        JsonNode profile = readJson(mockMvc.perform(get("/api/profiles/{id}", samId)).andExpect(status().isOk()));
        assertFields(profile, "id", "name", "email", "description", "tags");

        JsonNode listing = readJson(mockMvc.perform(get("/api/listings/{id}", tapId)).andExpect(status().isOk()));
        assertFields(listing, "id", "title", "description", "tags", "customerId");
    }

    @Test
    void listEndpointsReturnPages() throws Exception {
        mockMvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
        mockMvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());

        long samId = createSam();
        createListing(samId, "Leaking kitchen tap", "Kitchen tap leaks at the base", "plumbing");

        mockMvc.perform(get("/api/profiles")).andExpect(jsonPath("$.content.length()").value(1));
        mockMvc.perform(get("/api/listings")).andExpect(jsonPath("$.content.length()").value(1));
    }

    // ---------- replace (PUT) ----------

    @Test
    void putReplacesProfileAndKeepsId() throws Exception {
        long samId = createSam();

        mockMvc.perform(put("/api/profiles/{id}", samId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Sam R. Patel","email":"sam.patel@example.test",
                         "description":"Customer in South District","tags":["south-district"]}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(samId))
                .andExpect(jsonPath("$.name").value("Sam R. Patel"))
                .andExpect(jsonPath("$.email").value("sam.patel@example.test"))
                .andExpect(jsonPath("$.tags.length()").value(1))
                .andExpect(jsonPath("$.tags[0]").value("south-district"));
    }

    @Test
    void putWithMissingFieldIs400() throws Exception {
        long samId = createSam();

        mockMvc.perform(put("/api/profiles/{id}", samId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Only a name\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putReplacesListingIncludingOwner() throws Exception {
        long samId = createSam();
        long tapId = createListing(samId, "Leaking kitchen tap", "Kitchen tap leaks at the base", "plumbing");
        long riyaId = readJson(mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Riya Shah","email":"riya@example.test","description":"Customer in South District","tags":[]}
                        """)).andExpect(status().isCreated())).get("id").asLong();

        mockMvc.perform(put("/api/listings/{id}", tapId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Dripping kitchen tap","description":"Tap drips all night",
                         "tags":["plumbing","kitchen"],"customerId":%d}
                        """.formatted(riyaId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(tapId))
                .andExpect(jsonPath("$.title").value("Dripping kitchen tap"))
                .andExpect(jsonPath("$.tags.length()").value(2))
                .andExpect(jsonPath("$.customerId").value(riyaId));
    }

    // ---------- patch (PATCH) ----------

    @Test
    void patchOneFieldPreservesTheRest() throws Exception {
        long samId = createSam();

        mockMvc.perform(patch("/api/profiles/{id}", samId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Customer in East District\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Customer in East District"))
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.tags[0]").value("north-district"));

        long tapId = createListing(samId, "Leaking kitchen tap", "Kitchen tap leaks at the base", "plumbing");
        mockMvc.perform(patch("/api/listings/{id}", tapId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Leaking bathroom tap\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Leaking bathroom tap"))
                .andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
                .andExpect(jsonPath("$.tags[0]").value("plumbing"))
                .andExpect(jsonPath("$.customerId").value(samId));
    }

    @Test
    void patchWithExplicitNullIs400AndChangesNothing() throws Exception {
        long samId = createSam();

        mockMvc.perform(patch("/api/profiles/{id}", samId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":null,\"tags\":null,\"description\":\"Customer in West District\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("must not be null"))
                .andExpect(jsonPath("$.errors.tags").value("must not be null"));

        // Rejected as a whole: the valid description in the same body was not applied either.
        mockMvc.perform(get("/api/profiles/{id}", samId))
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.description").value("Customer in North District"));
    }

    @Test
    void patchWithBlankValueIs400() throws Exception {
        long samId = createSam();

        mockMvc.perform(patch("/api/profiles/{id}", samId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- search ----------

    @Test
    void tagSearchIgnoresCaseAndMatchesWholeTags() throws Exception {
        long samId = createSam();
        createListing(samId, "Leaking kitchen tap", "Kitchen tap leaks at the base", "plumbing");

        mockMvc.perform(get("/api/profiles/search").param("tag", "North-DISTRICT"))
                .andExpect(jsonPath("$.content.length()").value(1));
        mockMvc.perform(get("/api/listings/search").param("tag", "PLUMBING"))
                .andExpect(jsonPath("$.content.length()").value(1));

        // Part of a tag is not a match.
        mockMvc.perform(get("/api/listings/search").param("tag", "plumb"))
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void searchWithNoMatchesReturnsEmptyPage() throws Exception {
        createSam();

        mockMvc.perform(get("/api/profiles/search").param("tag", "nowhere"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(0));
        mockMvc.perform(get("/api/listings/search").param("tag", "roofing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void searchWithoutTagIs400() throws Exception {
        mockMvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", " ")).andExpect(status().isBadRequest());
    }

    // ---------- invalid input ----------

    @Test
    void invalidProfileInputIs400() throws Exception {
        // Missing name, badly formed email, blank tag.
        mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"not-an-email","description":"x","tags":[" "]}
                        """))
                .andExpect(status().isBadRequest());

        // Body that is not valid JSON.
        mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("{oops"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidListingInputIs400() throws Exception {
        mockMvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"","description":"Kitchen tap leaks","tags":["plumbing"]}
                        """))
                .andExpect(status().isBadRequest());
    }

    // ---------- missing records ----------

    @Test
    void missingRecordsAre404() throws Exception {
        mockMvc.perform(get("/api/profiles/{id}", 999_999)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/listings/{id}", 999_999)).andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/profiles/{id}", 999_999).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Nobody\"}")).andExpect(status().isNotFound());
        mockMvc.perform(put("/api/listings/{id}", 999_999).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Some title\",\"description\":\"Some description\",\"tags\":[],\"customerId\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listingForUnknownOwnerIs404() throws Exception {
        mockMvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base",
                         "tags":["plumbing"],"customerId":999999}
                        """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Customer profile with id 999999 not found"));
    }

    // ---------- owner lookups ----------

    @Test
    void ownerLookupForExistingAndUnknownOwner() throws Exception {
        long samId = createSam();

        // Existing owner with no listings yet: empty page, not 404.
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", samId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));

        // Unknown owner: 404.
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 999_999))
                .andExpect(status().isNotFound());
    }

    // ---------- duplicate email ----------

    @Test
    void duplicateEmailIs409EvenWithDifferentCase() throws Exception {
        createSam();

        mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Another Sam","email":"SAM@Example.TEST","description":"Customer in North District","tags":[]}
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void updatingToAnotherProfilesEmailIs409ButKeepingYourOwnIsFine() throws Exception {
        createSam();
        long alexId = readJson(mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Alex Kim","email":"alex@example.test","description":"Customer in East District","tags":["east-district"]}
                        """)).andExpect(status().isCreated())).get("id").asLong();

        mockMvc.perform(patch("/api/profiles/{id}", alexId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sam@example.test\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/profiles/{id}", alexId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Alex Kim","email":"sam@example.test","description":"Customer in East District","tags":[]}
                        """))
                .andExpect(status().isConflict());

        // Re-sending your own email in a PUT is not a conflict.
        mockMvc.perform(put("/api/profiles/{id}", alexId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Alex J. Kim","email":"alex@example.test","description":"Customer in East District","tags":[]}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alex J. Kim"));
    }

    // ---------- helpers ----------

    private String samJson() {
        return """
                {"name":"Sam Patel","email":"sam@example.test",
                 "description":"Customer in North District","tags":["north-district"]}
                """;
    }

    private long createSam() throws Exception {
        return readJson(mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(samJson()))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private long createListing(long customerId, String title, String description, String tag) throws Exception {
        String body = """
                {"title":"%s","description":"%s","tags":["%s"],"customerId":%d}
                """.formatted(title, description, tag, customerId);
        return readJson(mockMvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/listings/"))))
                .get("id").asLong();
    }

    private JsonNode readJson(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private void assertFields(JsonNode node, String... expected) {
        Set<String> actual = new TreeSet<>(node.propertyNames());
        assertThat(actual).isEqualTo(new TreeSet<>(List.of(expected)));
    }
}
