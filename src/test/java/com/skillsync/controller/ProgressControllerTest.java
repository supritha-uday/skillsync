package com.skillsync.controller;

// imports (ensure these are present at top of file)
import com.skillsync.repository.ActivityRepository;
import com.skillsync.repository.UserRepository;
import com.skillsync.service.ProgressBusinessService;
import com.skillsync.service.ProgressService;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.mockito.Mockito;

// existing imports for controllers, services, repos, etc.

@SpringBootTest
@AutoConfigureMockMvc // load full MVC stack but we'll provide mocks for dependencies
@ActiveProfiles("test")
@Import({ ProgressControllerTest.MockConfig.class, com.skillsync.test.TestMocksConfig.class })
class ProgressControllerTest {

    @TestConfiguration
    static class MockConfig {
        @Bean
        ProgressService progressService() {
            return Mockito.mock(ProgressService.class);
        }

        @Bean
        public ProgressBusinessService progressBusinessService() {
            return Mockito.mock(ProgressBusinessService.class);
        }

        @Bean
        public UserRepository userRepository() {
            return Mockito.mock(UserRepository.class);
        }

        @Bean
        public ActivityRepository activityRepository() {
            return Mockito.mock(ActivityRepository.class);
        }

        // mock JwtUtil so any security filters referencing it can be constructed
        @Bean
        public com.skillsync.security.JwtUtil jwtUtil() {
            return Mockito.mock(com.skillsync.security.JwtUtil.class);
        }

        // mock CustomUserDetailsService so jwtFilter/custom security wiring doesn't try to create real user repo beans
        @Bean
        public com.skillsync.service.CustomUserDetailsService customUserDetailsService() {
            return Mockito.mock(com.skillsync.service.CustomUserDetailsService.class);
        }
    }

    // rest of your test class unchanged
}
