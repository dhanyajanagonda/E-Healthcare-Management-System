package com.ehealthcare.security;

import com.ehealthcare.entity.Role;
import com.ehealthcare.entity.User;
import com.ehealthcare.exception.ApiException;
import com.ehealthcare.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Finds the logged-in user from the token and re-checks that the account still exists and is active. */
@Component
public class CurrentUser {

    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public User require(Role role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Please log in first");
        }
        Long id = (Long) auth.getPrincipal();
        User user = users.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please log in first"));
        if (user.getRole() != role) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been deactivated. Contact the administrator.");
        }
        return user;
    }
}
