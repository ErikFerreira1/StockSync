package com.erikferreira.stocksync.integration;

import com.erikferreira.stocksync.support.PostgreSQLIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class ApiInputSecurityIntegrationTest extends PostgreSQLIntegrationTest {

    @Autowired
    private MockMvc mvc;

    static Stream<String> pagedEndpoints() {
        return Stream.of("/products", "/orders", "/sales-channels", "/marketplace-listings",
                "/stock-movement/product/1", "/sync-events", "/sync-events/failed",
                "/sync-events/product/1", "/users");
    }

    @ParameterizedTest
    @MethodSource("pagedEndpoints")
    void shouldRejectUnknownSortBeforeQueryingTheDatabase(String path) throws Exception {
        mvc.perform(get(path).param("sort", "notAField,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unsupported sort field"));
    }

    @ParameterizedTest
    @MethodSource("pagedEndpoints")
    void shouldRejectSortingThroughCredentialRelations(String path) throws Exception {
        mvc.perform(get(path).param("sort", "salesChannel.integrationCredential.clientSecretEncrypted,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unsupported sort field"));
    }

    @ParameterizedTest
    @MethodSource("pagedEndpoints")
    void shouldValidateEverySortOrder(String path) throws Exception {
        mvc.perform(get(path).param("sort", "id,desc", "passwordHash,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unsupported sort field"));
    }

    @ParameterizedTest
    @CsvSource({
            "/products,name", "/orders,id", "/sales-channels,name", "/marketplace-listings,id",
            "/stock-movement/product/1,occurredAt", "/sync-events,timestamp",
            "/sync-events/failed,timestamp", "/sync-events/product/1,timestamp", "/users,username"
    })
    void shouldKeepSupportedSortingAndPagination(String path, String sort) throws Exception {
        mvc.perform(get(path).param("size", "1").param("sort", sort + ",asc", "id,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1));
    }

    @ParameterizedTest
    @CsvSource({"status,QA_INVALID", "productId,abc", "salesChannelId,abc", "orderId,abc"})
    void shouldHideInternalTypesInFilterBindingErrors(String field, String value) throws Exception {
        String response = mvc.perform(get("/sync-events").param(field, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].message").value("Invalid value"))
                .andReturn().getResponse().getContentAsString();
        assertNoInternalDetails(response);
    }

    @Test
    void shouldHideInternalTypesInPathBindingErrors() throws Exception {
        String response = mvc.perform(get("/products/qa-invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request parameter"))
                .andReturn().getResponse().getContentAsString();
        assertNoInternalDetails(response);
    }

    @Test
    void shouldNotReflectMalformedJsonOrSensitiveValues() throws Exception {
        String response = mvc.perform(post("/products").contentType("application/json")
                        .content("{\"basePrice\":{\"value\":\"SECRET_CANARY\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request body"))
                .andReturn().getResponse().getContentAsString();
        assertNoInternalDetails(response);
        assertThat(response).doesNotContain("SECRET_CANARY");
    }

    @Test
    void shouldPreserveUsefulConstraintValidationMessages() throws Exception {
        mvc.perform(post("/products").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("SKU is required")));
    }

    private static void assertNoInternalDetails(String response) {
        assertThat(response).doesNotContain("java.lang", "com.erikferreira", "org.springframework",
                "org.hibernate", "Failed to convert");
    }
}
