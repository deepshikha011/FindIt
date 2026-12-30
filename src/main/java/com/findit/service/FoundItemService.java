
package com.findit.service;

import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.findit.repository.MatchRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.findit.dto.FoundItemRequest;
import com.findit.dto.FoundItemResponse;
import com.findit.entity.FoundItem;
import com.findit.entity.User;
import com.findit.exception.ResourceNotFoundException;
import com.findit.repository.FoundItemRepository;
import com.findit.repository.UserRepository;

@Service
public class FoundItemService {

    private final FoundItemRepository foundItemRepository;
    private final UserRepository userRepository;
    private final MatchRepository matchRepository;
    private final MatchingService matchingService;

    public FoundItemService(
            FoundItemRepository foundItemRepository,
            UserRepository userRepository,
            MatchRepository matchRepository,
            MatchingService matchingService) {

        this.foundItemRepository = foundItemRepository;
        this.userRepository = userRepository;
        this.matchRepository = matchRepository;
        this.matchingService = matchingService;
    }

    // Create a new found item and check for potential matches
    public FoundItemResponse createFoundItem(FoundItemRequest request) {

        User loggedInUser = getLoggedInUser();

        FoundItem item = new FoundItem();

        mapRequestToEntity(request, item);

        // Assign the authenticated user as the owner
        item.setUser(loggedInUser);

        // Save the new found item first
        FoundItem savedItem = foundItemRepository.save(item);

        // Compare it against all existing lost items
        matchingService.matchFoundItem(savedItem);

        return mapToResponse(savedItem);
    }

    // Get all found items
    public List<FoundItemResponse> getAllFoundItems() {

        return foundItemRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get found items belonging to the logged-in user
    public List<FoundItemResponse> getMyFoundItems() {

        User loggedInUser = getLoggedInUser();

        return foundItemRepository
                .findByUser_Id(loggedInUser.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Update an existing found item
    @Transactional
    public FoundItemResponse updateFoundItem(
            Long id,
            FoundItemRequest request) {

        FoundItem item = foundItemRepository.findLockedById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Found item not found"));

        checkOwnership(item);
        if (matchingService.resolvedFound(id) || item.getStatus() != com.findit.entity.ItemStatus.AVAILABLE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Resolved reports cannot be edited.");
        }
        boolean unchanged = Objects.equals(item.getItemName(), request.getItemName())
                && Objects.equals(item.getDescription(), request.getDescription())
                && Objects.equals(item.getCategory(), request.getCategory())
                && Objects.equals(item.getColour(), request.getColour())
                && Objects.equals(item.getBrand(), request.getBrand())
                && Objects.equals(item.getLocation(), request.getLocation())
                && Objects.equals(item.getDateFound(), request.getDateFound())
                && Objects.equals(item.getImageUrl(), request.getImageUrl());
        mapRequestToEntity(request, item);

        FoundItem updatedItem = foundItemRepository.save(item);

        if (!unchanged) matchingService.matchFoundItem(updatedItem);
        return mapToResponse(updatedItem);
    }

    // Delete a found item
    @Transactional
    public void deleteFoundItem(Long id) {

        FoundItem item = foundItemRepository.findLockedById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Found item not found"));

        checkOwnership(item);

        var linked = matchRepository.findByFoundItem_Id(id);
        if (!matchRepository.removeIfUnclaimed(linked)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This report has a claim and must be kept for claim history. See My claims.");
        }
        foundItemRepository.delete(item);
    }

    // Get the currently authenticated user
    private User getLoggedInUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException("User is not authenticated");
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    // Check whether the logged-in user owns the item or is an ADMIN
    private void checkOwnership(FoundItem item) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException("User is not authenticated");
        }

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return;
        }

        User loggedInUser = getLoggedInUser();

        if (item.getUser() == null
                || !item.getUser().getId().equals(loggedInUser.getId())) {

            throw new AccessDeniedException(
                    "You are not allowed to modify this found item"
            );
        }
    }

    // Copy request data into entity
    private void mapRequestToEntity(
            FoundItemRequest request,
            FoundItem item) {

        item.setItemName(request.getItemName());
        item.setDescription(request.getDescription());
        item.setCategory(request.getCategory());
        item.setColour(request.getColour());
        item.setBrand(request.getBrand());
        item.setLocation(request.getLocation());
        item.setDateFound(request.getDateFound());

        // Cloudinary image details
        item.setImageUrl(request.getImageUrl());
        item.setImagePublicId(request.getImagePublicId());
    }

    // Convert entity into response DTO
    private FoundItemResponse mapToResponse(FoundItem item) {

        return new FoundItemResponse(
                item.getId(),
                item.getItemName(),
                item.getDescription(),
                item.getCategory(),
                item.getColour(),
                item.getBrand(),
                item.getLocation(),
                item.getDateFound(),
                item.getStatus(),
                item.getImageUrl(),
                item.getImagePublicId()
        );
    }
}
