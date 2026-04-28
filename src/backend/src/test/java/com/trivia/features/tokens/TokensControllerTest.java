package com.trivia.features.tokens;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for GET /api_token (T08 — tokens-be).
 *
 * Tests: command=request, command=reset, missing token param,
 * unknown token value, unknown command.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TokensControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ------------------------------------------------------------------
    // command=request
    // ------------------------------------------------------------------

    @Test
    void requestToken_returnsNewTokenWithResponseCode0() throws Exception {
        MvcResult result = mockMvc.perform(get("/api_token").param("command", "request"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response_code").value(0))
                .andExpect(jsonPath("$.response_message").value("Token Generated Successfully!"))
                .andExpect(jsonPath("$.token").isString())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        String token = json.get("token").asText();

        // UUID format: 8-4-4-4-12
        assertThat(token).matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    }

    @Test
    void requestToken_eachCallReturnsDistinctToken() throws Exception {
        String token1 = extractToken(
                mockMvc.perform(get("/api_token").param("command", "request"))
                        .andExpect(status().isOk())
                        .andReturn()
        );
        String token2 = extractToken(
                mockMvc.perform(get("/api_token").param("command", "request"))
                        .andExpect(status().isOk())
                        .andReturn()
        );

        assertThat(token1).isNotEqualTo(token2);
    }

    // ------------------------------------------------------------------
    // command=reset
    // ------------------------------------------------------------------

    @Test
    void resetToken_existingToken_returnsResponseCode0AndSameToken() throws Exception {
        // Arrange: create a token first
        String token = extractToken(
                mockMvc.perform(get("/api_token").param("command", "request"))
                        .andExpect(status().isOk())
                        .andReturn()
        );

        // Act + Assert
        mockMvc.perform(get("/api_token")
                        .param("command", "reset")
                        .param("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response_code").value(0))
                .andExpect(jsonPath("$.token").value(token))
                // response_message must be absent on reset (OTB contract)
                .andExpect(jsonPath("$.response_message").doesNotExist());
    }

    @Test
    void resetToken_missingTokenParam_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api_token").param("command", "reset"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void resetToken_unknownTokenValue_returnsNotFound() throws Exception {
        mockMvc.perform(get("/api_token")
                        .param("command", "reset")
                        .param("token", "00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ------------------------------------------------------------------
    // Unknown command
    // ------------------------------------------------------------------

    @Test
    void unknownCommand_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api_token").param("command", "destroy"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String extractToken(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString();
        return objectMapper.readTree(body).get("token").asText();
    }
}
