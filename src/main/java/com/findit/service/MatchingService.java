
package com.findit.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.findit.dto.MatchCandidateResponse;
import com.findit.entity.FoundItem;
import com.findit.entity.ItemStatus;
import com.findit.entity.LostItem;
import com.findit.entity.Match;
import com.findit.enums.ClaimStatus;
import com.findit.repository.ClaimRepository;
import com.findit.enums.MatchLevel;
import com.findit.enums.MatchStatus;
import com.findit.repository.FoundItemRepository;
import com.findit.repository.LostItemRepository;
import com.findit.repository.MatchRepository;

@Service
public class MatchingService {

    private static final Logger logger =
            LoggerFactory.getLogger(MatchingService.class);

    private static final int MINIMUM_MATCH_SCORE = 60;

    private final LostItemRepository lostItemRepository;
    private final FoundItemRepository foundItemRepository;
    private final ClaimRepository claims;
    private final MatchRepository matchRepository;
    private final NotificationService notificationService;
    private final AiMatchingService aiMatchingService;

    public MatchingService(
            LostItemRepository lostItemRepository,
            FoundItemRepository foundItemRepository,
            ClaimRepository claims,
            MatchRepository matchRepository,
            NotificationService notificationService,
            AiMatchingService aiMatchingService) {
        this.lostItemRepository = lostItemRepository;
        this.foundItemRepository = foundItemRepository;
        this.claims = claims;
        this.matchRepository = matchRepository;
        this.notificationService = notificationService;
        this.aiMatchingService = aiMatchingService;
    }

    @Transactional
    public List<MatchCandidateResponse> matchLostItem(LostItem lostItem) {
        List<FoundItem> foundItems =
                foundItemRepository.findByStatus(ItemStatus.AVAILABLE);

        List<MatchCandidateResponse> matches = new ArrayList<>();

        for (FoundItem foundItem : foundItems) {
            comparePair(lostItem, foundItem, matches);
        }

        return matches;
    }

    @Transactional
    public List<MatchCandidateResponse> matchFoundItem(FoundItem foundItem) {
        List<LostItem> lostItems = lostItemRepository.findAll();
        List<MatchCandidateResponse> matches = new ArrayList<>();

        for (LostItem lostItem : lostItems) {
            comparePair(lostItem, foundItem, matches);
        }

        return matches;
    }

    public boolean resolvedLost(Long id) {
        return claims.existsByMatch_LostItem_IdAndStatus(id, ClaimStatus.ACCEPTED);
    }

    public boolean resolvedFound(Long id) {
        return claims.existsByMatch_FoundItem_IdAndStatus(id, ClaimStatus.ACCEPTED);
    }

    private void comparePair(LostItem lost, FoundItem found, List<MatchCandidateResponse> results) {
        if (found.getStatus() != ItemStatus.AVAILABLE
                || Objects.equals(lost.getUser().getId(), found.getUser().getId())
                || resolvedLost(lost.getId()) || resolvedFound(found.getId())) return;

        Match existing = matchRepository.findByLostItem_IdAndFoundItem_Id(
                lost.getId(), found.getId()).orElse(null);
        if (existing != null && existing.getStatus() == MatchStatus.CONFIRMED) return;

        int score = calculateAiEnhancedScore(lost, found);
        if (score < MINIMUM_MATCH_SCORE) {
            // Keep claimed pairs for manual review and historical contact access.
            if (existing != null && !matchRepository.removeIfUnclaimed(List.of(existing))) {
                existing.setSimilarityScore(score);
                existing.setStatus(MatchStatus.REJECTED);
            }
            return;
        }
        if (existing == null) {
            saveMatch(lost, found, score);
        } else {
            existing.setSimilarityScore(score);
            existing.setMatchLevel(determineMatchLevel(score));
            existing.setStatus(MatchStatus.PENDING);
        }
        results.add(new MatchCandidateResponse(lost.getId(), found.getId(), score));
    }

    private int calculateAiEnhancedScore(
            LostItem lostItem, FoundItem foundItem) {

        int existingScore = calculateMatchScore(lostItem, foundItem);

        try {
            logger.info("Starting Jina AI comparison for lost item {} and found item {}",
                    lostItem.getId(), foundItem.getId());

            AiMatchingService.AiSimilarityResult aiResult =
                    aiMatchingService.compareItems(lostItem, foundItem);

            int aiScore = (int) Math.round(
                    aiResult.overallSimilarity() * 100);

            int finalScore = (existingScore + aiScore) / 2;

            logger.info("Jina AI comparison SUCCESS");
            logger.info("Traditional score: {}", existingScore);
            logger.info("AI score: {}", aiScore);
            logger.info("Final combined score: {}", finalScore);

            return finalScore;

        } catch (Exception exception) {
            logger.error("Jina AI comparison FAILED. Exception type: {}",
                    exception.getClass().getSimpleName());

            logger.warn("Using traditional matching score: {}",
                    existingScore);

            return existingScore;
        }
    }

    private void saveMatch(
            LostItem lostItem, FoundItem foundItem, int score) {

        Match match = new Match();
        match.setLostItem(lostItem);
        match.setFoundItem(foundItem);
        match.setSimilarityScore(score);
        match.setMatchLevel(determineMatchLevel(score));
        match.setStatus(MatchStatus.PENDING);

        matchRepository.save(match);

        notificationService.createNotification(
                lostItem.getUser(),
                "A possible match for your lost item '"
                        + lostItem.getItemName() + "' has been found!",
                "MATCH_FOUND");

        notificationService.createNotification(
                foundItem.getUser(),
                "Your found item '" + foundItem.getItemName()
                        + "' may match someone's lost item!",
                "MATCH_FOUND");

    }

    private MatchLevel determineMatchLevel(int score) {
        return score >= 85 ? MatchLevel.HIGH : MatchLevel.MEDIUM;
    }

    public int calculateMatchScore(
            LostItem lostItem, FoundItem foundItem) {

        int score = 0;

        score += compareText(
                lostItem.getItemName(), foundItem.getItemName(), 25);
        score += compareText(
                lostItem.getCategory(), foundItem.getCategory(), 10);
        score += compareText(
                lostItem.getColour(), foundItem.getColour(), 15);
        score += compareText(
                lostItem.getBrand(), foundItem.getBrand(), 20);
        score += compareText(
                lostItem.getLocation(), foundItem.getLocation(), 20);
        score += compareDates(
                lostItem.getDateLost(), foundItem.getDateFound());

        return score;
    }

    private int compareText(
            String first, String second, int maximumPoints) {

        if (first == null || second == null) {
            return 0;
        }

        String value1 = first.trim().toLowerCase();
        String value2 = second.trim().toLowerCase();

        if (value1.isEmpty() || value2.isEmpty()) {
            return 0;
        }

        if (value1.equals(value2)) {
            return maximumPoints;
        }

        if (value1.contains(value2) || value2.contains(value1)) {
            return maximumPoints / 2;
        }

        return 0;
    }

    private int compareDates(LocalDate lostDate, LocalDate foundDate) {
        if (lostDate == null || foundDate == null) {
            return 0;
        }

        long daysDifference = Math.abs(
                ChronoUnit.DAYS.between(lostDate, foundDate));

        if (daysDifference == 0) return 10;
        if (daysDifference <= 3) return 8;
        if (daysDifference <= 7) return 5;

        return 0;
    }
}
