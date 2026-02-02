package com.c208.loggy.testsupport;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.entity.User;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

public final class TestAuth {
    private TestAuth() {
    }

    public static RequestPostProcessor user(Long id) {
        return request -> {
            CustomUserDetails details = userDetails(id);
            Authentication authentication = new UsernamePasswordAuthenticationToken(
                    details, null, details.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            request.setUserPrincipal(authentication);
            return request;
        };
    }

    public static CustomUserDetails userDetails(Long id) {
        User user = User.builder()
                .email("user" + id + "@test.com")
                .passwordHash("pw")
                .displayName("User" + id)
                .build();
        ReflectionTestUtils.setField(user, "id", id);
        return new CustomUserDetails(user);
    }
}
