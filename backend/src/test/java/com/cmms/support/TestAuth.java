package com.cmms.support;

import com.cmms.security.AppUserDetailsService;
import com.cmms.security.AppUserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Authenticates the CURRENT thread as a real, DB-backed user (real roles/permissions, no mocking). */
@Component
public class TestAuth {

    @Autowired
    private AppUserDetailsService userDetailsService;

    public AppUserPrincipal loginAs(String username) {
        AppUserPrincipal principal = (AppUserPrincipal) userDetailsService.loadUserByUsername(username);
        var authToken = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authToken);
        return principal;
    }

    public void clear() {
        SecurityContextHolder.clearContext();
    }
}
