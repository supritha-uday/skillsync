// src/test/java/com/skillsync/TestApplication.java
package com.skillsync;

import com.skillsync.controller.TestAuthController;
import com.skillsync.config.TestJwtFilterConfig;
import com.skillsync.config.TestOverridesConfig;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.client.OAuth2ClientAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.autoconfigure.security.saml2.Saml2RelyingPartyAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * TestApplication - base configuration used explicitly by integration tests.
 *
 * Prevents accidental auto-detection of test-only helper classes by excluding them from component scan.
 * Tests that *need* a test helper should explicitly @Import(...) it.
 */
@Configuration
@EnableAutoConfiguration(exclude = {
        SecurityAutoConfiguration.class,
        SecurityFilterAutoConfiguration.class,
        UserDetailsServiceAutoConfiguration.class,
        OAuth2ClientAutoConfiguration.class,
        OAuth2ClientWebSecurityAutoConfiguration.class,
        OAuth2ResourceServerAutoConfiguration.class,
        Saml2RelyingPartyAutoConfiguration.class
})
@ComponentScan(
        basePackages = "com.skillsync",
        excludeFilters = {
                // exclude test-only controllers/configs so they won't be automatically registered
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = {
                        TestAuthController.class,
                        TestJwtFilterConfig.class,
                        TestOverridesConfig.class
                })
        }
)
@ActiveProfiles("test")
@SpringBootTest
@Import({ TestBeansConfig.class }) // TestSecurityConfig removed; we use SecurityMockMvc post-processors in tests
public class TestApplication {
    // intentionally empty
}
