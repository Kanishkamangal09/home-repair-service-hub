package edu.sst.homerepairservicehub;

import edu.sst.homerepairservicehub.service.CustomerProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Simulates a bug inside the service to check that catchAll returns a safe 500
 * without leaking the exception's details.
 */
@SpringBootTest
@AutoConfigureMockMvc
class UnexpectedErrorTests {

    @Autowired
    private MockMvc mockMvc;

    // Replaces the real service with a Mockito mock for this test class only.
    @MockitoBean
    private CustomerProfileService profileService;

    @Test
    void unexpectedExceptionBecomesSafe500() throws Exception {
        given(profileService.findById(1L)).willThrow(new IllegalStateException("simulated database failure"));

        mockMvc.perform(get("/api/profiles/{id}", 1))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/profiles/1"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }
}
