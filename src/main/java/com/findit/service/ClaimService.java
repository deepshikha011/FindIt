
package com.findit.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.findit.dto.ClaimRequest;
import com.findit.dto.ClaimResponse;
import com.findit.entity.Claim;
import com.findit.entity.Match;
import com.findit.entity.ItemStatus;
import com.findit.enums.MatchStatus;
import com.findit.repository.LostItemRepository;
import com.findit.repository.FoundItemRepository;
import com.findit.entity.User;
import com.findit.enums.ClaimStatus;
import com.findit.exception.ResourceNotFoundException;
import com.findit.repository.ClaimRepository;
import com.findit.repository.MatchRepository;
import com.findit.repository.UserRepository;

@Service
public class ClaimService {

    private final LostItemRepository lostItems;
    private final FoundItemRepository foundItems;
    private final ClaimRepository claimRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public ClaimService(
            LostItemRepository lostItems,
            FoundItemRepository foundItems,
            ClaimRepository claimRepository,
            MatchRepository matchRepository,
            UserRepository userRepository,
            NotificationService notificationService) {

        this.lostItems = lostItems;
        this.foundItems = foundItems;
        this.claimRepository = claimRepository;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public ClaimResponse submitClaim(ClaimRequest request) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User claimant = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Match match = lockPair(request.getMatchId());

        if (!match.getLostItem().getUser().getId()
                .equals(claimant.getId())) {

            throw new AccessDeniedException(
                    "You are not allowed to claim this match");
        }

        requireAvailable(match);
        if (match.getStatus() != MatchStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This match is no longer active.");
        }
        boolean claimExists =
                claimRepository.existsByMatch_IdAndStatusIn(
                        match.getId(),
                        List.of(
                                ClaimStatus.PENDING,
                                ClaimStatus.ACCEPTED
                        )
                );

        if (claimExists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An active claim already exists for this match"
            );
        }

        Claim claim = new Claim();

        claim.setMatch(match);
        claim.setClaimant(claimant);
        claim.setClaimMessage(request.getClaimMessage());
        claim.setStatus(ClaimStatus.PENDING);

        Claim savedClaim = claimRepository.save(claim);

        // Notify the finder
        User finder = match.getFoundItem().getUser();

        notificationService.createNotification(
                finder,
                "Someone has submitted a claim for your found item '"
                        + match.getFoundItem().getItemName() + "'.",
                "CLAIM_SUBMITTED"
        );

        return mapToResponse(savedClaim);
    }

    @Transactional(readOnly = true)
    public List<ClaimResponse> getReceivedClaims() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User finder = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        List<Claim> claims =
                claimRepository
                        .findByMatch_FoundItem_User_IdOrderByCreatedAtDesc(
                                finder.getId()
                        );

        return claims.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public ClaimResponse approveClaim(Long claimId) {

        return reviewClaim(claimId, ClaimStatus.ACCEPTED);
    }

    @Transactional
    public ClaimResponse rejectClaim(Long claimId) {

        return reviewClaim(claimId, ClaimStatus.REJECTED);
    }

    private ClaimResponse reviewClaim(
            Long claimId,
            ClaimStatus newStatus) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User finder = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Long matchId = claimRepository.findMatchIdById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        Match match = lockPair(matchId);
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Claim not found"));

        if (!claim.getMatch().getFoundItem().getUser().getId()
                .equals(finder.getId())) {

            throw new AccessDeniedException(
                    "You are not allowed to review this claim");
        }

        if (claim.getStatus() != ClaimStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This claim has already been reviewed"
            );
        }

        if (newStatus == ClaimStatus.ACCEPTED) {
            requireAvailable(match);
            if (match.getStatus() != MatchStatus.PENDING) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "The reports no longer match. This claim cannot be approved.");
            }
            match.setStatus(MatchStatus.CONFIRMED);
            match.getFoundItem().setStatus(ItemStatus.CLAIMED);
            closeAlternatives(match);
        }
        claim.setStatus(newStatus);
        claim.setReviewedBy(finder);
        claim.setReviewedAt(LocalDateTime.now());

        Claim updatedClaim = claimRepository.save(claim);

        // Notify the claimant about the decision
        String itemName =
                updatedClaim.getMatch().getFoundItem().getItemName();

        String message;
        String notificationType;

        if (newStatus == ClaimStatus.ACCEPTED) {

            message = "Your claim for '" + itemName
                    + "' has been approved!";

            notificationType = "CLAIM_APPROVED";

        } else {

            message = "Your claim for '" + itemName
                    + "' has been rejected.";

            notificationType = "CLAIM_REJECTED";
        }

        notificationService.createNotification(
                updatedClaim.getClaimant(),
                message,
                notificationType
        );

        return mapToResponse(updatedClaim);
    }

    // Lock reports in a consistent order before loading mutable claims or matches.
    private Match lockPair(Long matchId) {
        var ids = matchRepository.findItemIds(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found"));
        lostItems.findLockedById(ids.getLostId())
                .orElseThrow(() -> new ResourceNotFoundException("Lost report not found"));
        foundItems.findLockedById(ids.getFoundId())
                .orElseThrow(() -> new ResourceNotFoundException("Found report not found"));
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found"));
    }

    private void requireAvailable(Match match) {
        if (match.getFoundItem().getStatus() != ItemStatus.AVAILABLE
                || claimRepository.existsByMatch_FoundItem_IdAndStatus(
                        match.getFoundItem().getId(), ClaimStatus.ACCEPTED)
                || claimRepository.existsByMatch_LostItem_IdAndStatus(
                        match.getLostItem().getId(), ClaimStatus.ACCEPTED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A claim for this item was already approved.");
        }
    }

    private void closeAlternatives(Match winner) {
        var others = matchRepository.findByLostItem_IdOrFoundItem_Id(
                winner.getLostItem().getId(), winner.getFoundItem().getId())
                .stream().filter(m -> !m.getId().equals(winner.getId())).toList();
        if (others.isEmpty()) return;
        for (Match other : others) {
            if (other.getStatus() == MatchStatus.PENDING) other.setStatus(MatchStatus.REJECTED);
        }
        var ids = others.stream().map(Match::getId).toList();
        for (Claim other : claimRepository.findByMatch_IdInAndStatus(ids, ClaimStatus.PENDING)) {
            other.setStatus(ClaimStatus.REJECTED);
            other.setReviewedAt(LocalDateTime.now());
            notificationService.createNotification(other.getClaimant(),
                    "Claim #" + other.getId() + " closed because another claim was approved.",
                    "CLAIM_REJECTED");
        }
    }

    @Transactional
    public ClaimResponse markReturned(Long claimId) {
        Long matchId = claimRepository.findMatchIdById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        Match match = lockPair(matchId);
        var found = match.getFoundItem();
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        if (!found.getUser().getEmail().equals(email)) {
            throw new AccessDeniedException("Only the finder can confirm handover.");
        }
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        if (claim.getStatus() != ClaimStatus.ACCEPTED || found.getStatus() == ItemStatus.RETURNED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This claim is not awaiting handover.");
        }
        found.setStatus(ItemStatus.RETURNED);
        match.setStatus(MatchStatus.CONFIRMED);
        closeAlternatives(match);
        notificationService.createNotification(claim.getClaimant(),
                "The finder confirmed handover for claim #" + claimId + ".", "CLAIM_RETURNED");
        return mapToResponse(claim);
    }

    private ClaimResponse mapToResponse(Claim claim) {

        ClaimResponse response = new ClaimResponse();

        response.setId(claim.getId());
        response.setItemStatus(claim.getMatch().getFoundItem().getStatus().name());
        response.setMatchId(claim.getMatch().getId());
        response.setClaimMessage(claim.getClaimMessage());
        response.setStatus(claim.getStatus());
        response.setClaimantName(
                claim.getClaimant().getFullName()
        );
        response.setCreatedAt(claim.getCreatedAt());

        return response;
    }

    @Transactional(readOnly = true)
    public List<ClaimResponse> getSubmittedClaims() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User claimant = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return claimRepository.findByClaimant_IdOrderByCreatedAtDesc(claimant.getId())
                .stream().map(this::mapToResponse).toList();
    }
}
