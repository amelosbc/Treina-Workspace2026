package com.amelosbc.taskmanager.infrastructure.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import static org.assertj.core.api.Assertions.assertThat;

class DevMockAuthProfileTest {

    @Test
    @DisplayName("O mock de autenticação vale só nos perfis dev e test, nunca no perfil default")
    void mockFilterIsRestrictedToDevAndTestProfiles() {
        Profile profile = DevMockAuthFilter.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactlyInAnyOrder("dev", "test");
    }
}
