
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

import com.findit.dto.LostItemRequest;
import com.findit.dto.LostItemResponse;
import com.findit.entity.LostItem;
import com.findit.entity.User;
import com.findit.exception.ResourceNotFoundException;
import com.findit.repository.LostItemRepository;
import com.findit.repository.UserRepository;

@Service
public class LostItemService {

    private final LostItemRepository lostItemRepository;
    private final UserRepository userRepository;
    private final MatchRepository matchRepository;
    private final MatchingService matchingService;

    public LostItemService(
            LostItemRepository lostItemRepository,
            UserRepository userRepository,
            MatchRepository matchRepository,
            MatchingService matchingService) {

        this.lostItemRepository = lostItemRepository;
        this.userRepository = userRepository;
        this.matchRepository = matchRepository;
        this.matchingService = matchingService;
    }

    // Create a new lost item and check for potential matches
    public LostItemResponse createLostItem(LostItemRequest request) {

        User loggedInUser = getLoggedInUser();

        LostItem item = new LostItem();

        mapRequestToEntity(request, item);

        item.setUser(loggedInUser);

        // Save the new lost item first
        LostItem savedItem = lostItemRepository.save(item);

        // Compare it against available found items
        matchingService.matchLostItem(savedItem);

        return mapToResponse(savedItem);
    }

    // Get all lost items
    public List<LostItemResponse> getAllLostItems() {

        return lostItemRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get lost items reported by the currently logged-in user
    public List<LostItemResponse> getMyLostItems() {

        User loggedInUser = getLoggedInUser();

        return lostItemRepository
                .findByUser_Id(loggedInUser.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Search by item name
    public List<LostItemResponse> searchLostItems(String itemName) {

        return lostItemRepository
                .findByItemNameContainingIgnoreCase(itemName)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Search by category
    public List<LostItemResponse> searchLostItemsByCategory(String category) {

        return lostItemRepository
                .findByCategoryContainingIgnoreCase(category)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Search by colour
    public List<LostItemResponse> searchLostItemsByColour(String colour) {

        return lostItemRepository
                .findByColourContainingIgnoreCase(colour)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Search by location
    public List<LostItemResponse> searchLostItemsByLocation(String location) {

        return lostItemRepository
                .findByLocationContainingIgnoreCase(location)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Combined search using optional filters
    public List<LostItemResponse> searchLostItemsByFilters(
            String itemName,
            String category,
            String colour,
            String location) {

        return lostItemRepository.searchLostItems(
                itemName == null ? "" : itemName.trim(),
                category == null ? "" : category.trim(),
                colour == null ? "" : colour.trim(),
                location == null ? "" : location.trim()
        )
        .stream()
        .map(this::mapToResponse)
        .toList();
    }

    // Update an existing lost item
    @Transactional
    public LostItemResponse updateLostItem(
            Long id,
            LostItemRequest request) {

        LostItem item = lostItemRepository.findLockedById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Lost item not found"));

        checkOwnership(item);
        if (matchingService.resolvedLost(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Resolved reports cannot be edited.");
        }
        boolean unchanged = Objects.equals(item.getItemName(), request.getItemName())
                && Objects.equals(item.getDescription(), request.getDescription())
                && Objects.equals(item.getCategory(), request.getCategory())
                && Objects.equals(item.getColour(), request.getColour())
                && Objects.equals(item.getBrand(), request.getBrand())
                && Objects.equals(item.getLocation(), request.getLocation())
                && Objects.equals(item.getDateLost(), request.getDateLost())
                && Objects.equals(item.getImageUrl(), request.getImageUrl());
        mapRequestToEntity(request, item);

        LostItem updatedItem = lostItemRepository.save(item);

        if (!unchanged) matchingService.matchLostItem(updatedItem);
        return mapToResponse(updatedItem);
    }

    // Delete a lost item
    @Transactional
    public void deleteLostItem(Long id) {

        LostItem item = lostItemRepository.findLockedById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Lost item not found"));

        checkOwnership(item);

        var linked = matchRepository.findByLostItem_Id(id);
        if (!matchRepository.removeIfUnclaimed(linked)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This report has a claim and must be kept for claim history. See My claims.");
        }
        lostItemRepository.delete(item);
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
    private void checkOwnership(LostItem item) {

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
                    "You are not allowed to modify this lost item"
            );
        }
    }

    // Copy request data into entity
    private void mapRequestToEntity(
            LostItemRequest request,
            LostItem item) {

        item.setItemName(request.getItemName());
        item.setDescription(request.getDescription());
        item.setCategory(request.getCategory());
        item.setColour(request.getColour());
        item.setBrand(request.getBrand());
        item.setLocation(request.getLocation());
        item.setDateLost(request.getDateLost());

        item.setImageUrl(request.getImageUrl());
        item.setImagePublicId(request.getImagePublicId());
    }

    // Convert entity into response DTO
    private LostItemResponse mapToResponse(LostItem item) {

        return new LostItemResponse(
                item.getId(),
                item.getItemName(),
                item.getDescription(),
                item.getCategory(),
                item.getColour(),
                item.getBrand(),
                item.getLocation(),
                item.getDateLost(),
                item.getImageUrl(),
                item.getImagePublicId()
        );
    }
}
