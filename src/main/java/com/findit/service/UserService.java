
package com.findit.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.findit.dto.ContactPreferenceRequest;
import com.findit.entity.User;
import com.findit.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public void updateContactPreferences(ContactPreferenceRequest request) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        user.setShareEmail(request.isShareEmail());
        user.setSharePhone(request.isSharePhone());

        userRepository.save(user);
    }

    public record ContactPreferences(boolean shareEmail, boolean sharePhone, String phone) {}

    public ContactPreferences getContactPreferences() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email).orElseThrow();
        return new ContactPreferences(user.isShareEmail(), user.isSharePhone(), user.getPhone());
    }
}
