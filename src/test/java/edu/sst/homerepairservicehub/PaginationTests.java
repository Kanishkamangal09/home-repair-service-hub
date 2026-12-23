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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * All five collection routes return a page object, sorted by ID ascending,
 * with page (default 0, min 0) and size (default 10, 1 to 100).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PaginationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private long ownerId;

    // 12 profiles tagged "north-district"; the first one owns 12 listings tagged "plumbing".
    @BeforeEach
    void createTwelveOfEach() throws Exception {
        for (int i = 1; i <= 12; i++) {
            long id = idOf(mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                    {"name":"Customer %d","email":"customer%d@example.test",
                     "description":"Customer in North District","tags":["north-district"]}
                    """.formatted(i, i))).andExpect(status().isCreated()));
            if (i == 1) {
                ownerId = id;
            }
        }
        for (int i = 1; i <= 12; i++) {
            mockMvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content("""
                    {"title":"Repair job %d","description":"Something needs fixing","tags":["plumbing"],"customerId":%d}
                    """.formatted(i, ownerId))).andExpect(status().isCreated());
        }
    }

    @Test
    void defaultsArePage0Size10() throws Exception {
        for (String path : allFiveRoutes()) {
            mockMvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(10))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(10))
                    .andExpect(jsonPath("$.totalElements").value(12))
                    .andExpect(jsonPath("$.totalPages").value(2))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(false));
        }
    }

    @Test
    void secondPageHoldsTheRest() throws Exception {
        for (String path : allFiveRoutes()) {
            mockMvc.perform(get(path).param("page", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.page").value(1))
                    .andExpect(jsonPath("$.totalElements").value(12))
                    .andExpect(jsonPath("$.first").value(false))
                    .andExpect(jsonPath("$.last").value(true));
        }
    }

    @Test
    void resultsAreSortedByIdAscendingAcrossPages() throws Exception {
        for (String path : allFiveRoutes()) {
            List<Long> ids = new ArrayList<>();
            for (int page = 0; page < 3; page++) {
                JsonNode body = readJson(mockMvc.perform(get(path).param("page", "" + page).param("size", "5")));
                for (JsonNode item : body.get("content")) {
                    ids.add(item.get("id").asLong());
                }
            }
            assertThat(ids).hasSize(12).isSorted().doesNotHaveDuplicates();
        }
    }

    @Test
    void outOfRangePageIsEmptyWithCorrectTotals() throws Exception {
        for (String path : allFiveRoutes()) {
            mockMvc.perform(get(path).param("page", "50"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty())
                    .andExpect(jsonPath("$.page").value(50))
                    .andExpect(jsonPath("$.totalElements").value(12))
                    .andExpect(jsonPath("$.totalPages").value(2))
                    .andExpect(jsonPath("$.first").value(false))
                    .andExpect(jsonPath("$.last").value(true));
        }
    }

    @Test
    void veryLargePageIsStillAnEmptyPage() throws Exception {
        mockMvc.perform(get("/api/profiles").param("page", "100000000").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(12));
    }

    @Test
    void noMatchesGivesEmptyPageWithFirstAndLastTrue() throws Exception {
        for (String path : List.of("/api/profiles/search?tag=nowhere", "/api/listings/search?tag=roofing")) {
            for (String page : List.of("0", "3")) {
                mockMvc.perform(get(path).param("page", page))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.content").isEmpty())
                        .andExpect(jsonPath("$.totalElements").value(0))
                        .andExpect(jsonPath("$.totalPages").value(0))
                        .andExpect(jsonPath("$.first").value(true))
                        .andExpect(jsonPath("$.last").value(true));
            }
        }
        // An existing owner with no listings is an empty page, not a 404.
        long lastId = ownerId + 11;
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", lastId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void tagSearchCountsEachRecordOnce() throws Exception {
        // "Pipes" and "pipes" are two stored tags but one match for a case-insensitive search.
        mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Riya Shah","email":"riya@example.test","description":"Customer in South District",
                 "tags":["Pipes","pipes"]}
                """)).andExpect(status().isCreated());
        mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Alex Kim","email":"alex@example.test","description":"Customer in East District",
                 "tags":["pipes"]}
                """)).andExpect(status().isCreated());

        mockMvc.perform(get("/api/profiles/search").param("tag", "PIPES").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void sizeCanBe1To100() throws Exception {
        mockMvc.perform(get("/api/profiles").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalPages").value(12));
        mockMvc.perform(get("/api/profiles").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(12))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void invalidPagingIs400OnEveryRoute() throws Exception {
        for (String path : allFiveRoutes()) {
            mockMvc.perform(get(path).param("page", "-1"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.page").exists());
            mockMvc.perform(get(path).param("size", "0"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.size").exists());
            mockMvc.perform(get(path).param("size", "101"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.size").exists());
            mockMvc.perform(get(path).param("page", "abc"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.page").value("must be a whole number"));
        }
    }

    // ---------- helpers ----------

    private List<String> allFiveRoutes() {
        return List.of(
                "/api/profiles",
                "/api/profiles/search?tag=north-district",
                "/api/listings",
                "/api/listings/search?tag=plumbing",
                "/api/listings/by-owner/" + ownerId);
    }

    private JsonNode readJson(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private long idOf(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }
}
