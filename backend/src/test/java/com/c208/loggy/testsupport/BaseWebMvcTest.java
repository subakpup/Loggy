package com.c208.loggy.testsupport;

import com.c208.loggy.config.security.jwt.JwtAuthenticationFilter;
import org.junit.jupiter.api.AfterEach;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.context.SecurityContextHolder;

public abstract class BaseWebMvcTest {
    @MockBean
    protected JwtAuthenticationFilter jwtAuthenticationFilter;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }
}
