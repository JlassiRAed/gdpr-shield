package io.github.jlassiraed.gdpr.example;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.jlassiraed.gdpr.core.erasure.application.ErasedDataPurgeService;
import io.github.jlassiraed.gdpr.provider.vault.key.application.FakeVault;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:example",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "gdpr.purge.delay=0s"})
@AutoConfigureMockMvc
class KeycloakVaultPostgresJpaExampleTest {

    private static final FakeVault VAULT = new FakeVault();

    @DynamicPropertySource
    static void useTheFakeVault(DynamicPropertyRegistry registry) {
        registry.add("gdpr.vault.address", VAULT::address);
        registry.add("gdpr.vault.token", () -> "test-token");
    }

    @Autowired
    MockMvc http;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ErasedDataPurgeService purge;

    // Replaces the decoder that would contact Keycloak.
    @MockitoBean
    JwtDecoder jwtDecoder;

    @Test
    void protectsTheProfileOfTheUserAndErasesIt() throws Exception {
        String sub = UUID.randomUUID().toString();
        RequestPostProcessor user = jwt().jwt(token -> token
                .subject(sub)
                .issuer("http://localhost:8080/realms/demo"));

        http.perform(put("/profile").with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"john@example.com\"}"))
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select email from profile where id = ?", String.class, sub))
                .startsWith("gdpr:");
        http.perform(get("/profile").with(user)).andExpect(jsonPath("$.email").value("john@example.com"));
        http.perform(delete("/profile").with(user)).andExpect(status().isNoContent());
        http.perform(get("/profile").with(user)).andExpect(status().isGone());

        purge.purge();

        assertThat(jdbc.queryForObject("select email from profile where id = ?", String.class, sub))
                .isNull();
        http.perform(get("/profile").with(user)).andExpect(status().isNotFound());
    }

    @Test
    void refusesAnonymousRequests() throws Exception {
        http.perform(get("/profile")).andExpect(status().isUnauthorized());
    }
}
