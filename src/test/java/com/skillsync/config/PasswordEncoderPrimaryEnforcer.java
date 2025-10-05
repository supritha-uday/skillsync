package com.skillsync.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Test helper: enforces exactly one @Primary PasswordEncoder bean in the test context.
 *
 * Behavior:
 * - Clears the 'primary' flag on all PasswordEncoder bean definitions.
 * - If a bean with name 'passwordEncoder' exists, marks it primary.
 * - Otherwise marks the first found PasswordEncoder bean primary.
 *
 * This avoids NoUniqueBeanDefinitionException caused by multiple @Primary encoders
 * defined in different test helper configs.
 */
@TestConfiguration
public class PasswordEncoderPrimaryEnforcer {

    @Bean
    public static BeanFactoryPostProcessor enforceSinglePrimaryPasswordEncoder() {
        return (ConfigurableListableBeanFactory bf) -> {
            String[] names = bf.getBeanNamesForType(PasswordEncoder.class, true, false);
            if (names == null || names.length == 0) {
                return; // nothing to do
            }

            // Clear primary on all PasswordEncoder beans
            for (String n : names) {
                if (bf.containsBeanDefinition(n)) {
                    BeanDefinition bd = bf.getBeanDefinition(n);
                    bd.setPrimary(false);
                }
            }

            // Prefer the bean named "passwordEncoder" if present, otherwise pick the first one
            String toPrimary = null;
            for (String n : names) {
                if ("passwordEncoder".equals(n)) {
                    toPrimary = n;
                    break;
                }
            }
            if (toPrimary == null) {
                toPrimary = names[0];
            }

            if (bf.containsBeanDefinition(toPrimary)) {
                bf.getBeanDefinition(toPrimary).setPrimary(true);
            }
        };
    }
}
