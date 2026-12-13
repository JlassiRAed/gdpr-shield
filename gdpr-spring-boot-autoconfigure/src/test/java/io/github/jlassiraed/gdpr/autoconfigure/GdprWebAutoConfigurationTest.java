package io.github.jlassiraed.gdpr.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.jlassiraed.gdpr.core.access.domain.AccessDeniedException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RestController;

class GdprWebAutoConfigurationTest {

    private static final AutoConfigurations WEB = AutoConfigurations.of(GdprWebAutoConfiguration.class);

    @Test
    void answersARefusedAccessWithAForbiddenStatus() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new RefusingController())
                .setControllerAdvice(new AccessDeniedHandler())
                .build();

        mvc.perform(delete("/profile")).andExpect(status().isForbidden());
    }

    @Test
    void handlesRefusalsInAWebApplication() {
        new WebApplicationContextRunner()
                .withConfiguration(WEB)
                .run(context -> assertThat(context).hasSingleBean(AccessDeniedHandler.class));
    }

    @Test
    void staysOutOfOtherApplications() {
        new ApplicationContextRunner()
                .withConfiguration(WEB)
                .run(context -> assertThat(context).doesNotHaveBean(AccessDeniedHandler.class));
    }

    @RestController
    static class RefusingController {

        @DeleteMapping("/profile")
        void forget() {
            throw new AccessDeniedException("Missing authority gdpr:erase");
        }
    }
}
