
package com.findit.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.findit.dto.ContactPreferenceRequest;
import com.findit.service.UserService;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PutMapping("/contact-preferences")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<String> updateContactPreferences(
            @RequestBody ContactPreferenceRequest request) {

        userService.updateContactPreferences(request);

        return ResponseEntity.ok(
                "Contact preferences updated successfully"
        );
    }

    @org.springframework.web.bind.annotation.GetMapping("/contact-preferences")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<UserService.ContactPreferences> getContactPreferences() {
        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore())
                .body(userService.getContactPreferences());
    }
}
