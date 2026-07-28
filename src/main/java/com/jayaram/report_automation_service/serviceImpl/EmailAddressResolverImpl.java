package com.jayaram.report_automation_service.serviceImpl;

import com.jayaram.report_automation_service.security.AuthenticatedUserPrincipal;
import com.jayaram.report_automation_service.service.EmailAddressResolver;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmailAddressResolverImpl implements EmailAddressResolver {

    @Override
    public String resolveCurrentUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthenticated");
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof AuthenticatedUserPrincipal userPrincipal) {
            String email = userPrincipal.getEmail();
            if (email != null && !email.isBlank()) {
                return email.trim();
            }
        }

        if (principal instanceof UserDetails userDetails) {
            String username = userDetails.getUsername();
            if (username != null && username.contains("@")) {
                return username.trim();
            }
        }

        if (principal instanceof String text && text.contains("@")) {
            return text.trim();
        }

        String name = authentication.getName();
        if (name != null && name.contains("@")) {
            return name.trim();
        }

        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user email not available in token");
    }
}
