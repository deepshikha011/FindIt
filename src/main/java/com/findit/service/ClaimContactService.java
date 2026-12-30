
package com.findit.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.findit.dto.ContactShareResponse;
import com.findit.entity.Claim;
import com.findit.entity.User;
import com.findit.enums.ClaimStatus;
import com.findit.exception.ResourceNotFoundException;
import com.findit.repository.ClaimRepository;
import com.findit.repository.UserRepository;

@Service
public class ClaimContactService {

    private final ClaimRepository claimRepository;
    private final UserRepository userRepository;

    public ClaimContactService(
            ClaimRepository claimRepository,
            UserRepository userRepository) {

        this.claimRepository = claimRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ContactShareResponse getFinderContact(Long claimId) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User loggedInUser = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Claim not found"));

        // Only the claimant can request the finder's contact.
        if (!claim.getClaimant().getId().equals(loggedInUser.getId())) {
            throw new AccessDeniedException(
                    "You are not allowed to view this contact");
        }

        // Contact details are available only after approval.
        if (claim.getStatus() != ClaimStatus.ACCEPTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Contact details are available only after claim approval");
        }

        User finder = claim.getMatch().getFoundItem().getUser();

        ContactShareResponse response = new ContactShareResponse();
        response.setFinderName(finder.getFullName());

        // Both users must consent to email sharing.
        if (loggedInUser.isShareEmail() && finder.isShareEmail()) {
            response.setEmail(finder.getEmail());
        }

        // Both users must consent to phone sharing.
        if (loggedInUser.isSharePhone() && finder.isSharePhone()) {
            response.setPhone(finder.getPhone());
        }

        return response;
    }
}
