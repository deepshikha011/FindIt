
package com.findit.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.findit.dto.MatchResponse;
import com.findit.entity.Match;
import com.findit.entity.User;
import com.findit.repository.MatchRepository;
import com.findit.repository.UserRepository;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final UserRepository userRepository;

    public MatchService(
            MatchRepository matchRepository,
            UserRepository userRepository) {

        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> getMyMatches() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        Long userId = user.getId();

        List<Match> lostMatches =
                matchRepository.findByLostItem_User_Id(userId);

        List<Match> foundMatches =
                matchRepository.findByFoundItem_User_Id(userId);

        Map<Long, Match> uniqueMatches = new LinkedHashMap<>();

        for (Match match : lostMatches) {
            uniqueMatches.put(match.getId(), match);
        }

        for (Match match : foundMatches) {
            uniqueMatches.put(match.getId(), match);
        }

        return uniqueMatches.values()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    private MatchResponse convertToResponse(Match match) {

        return new MatchResponse(
                match.getId(),

                match.getLostItem().getId(),
                match.getLostItem().getItemName(),
                match.getLostItem().getImageUrl(),

                match.getFoundItem().getId(),
                match.getFoundItem().getItemName(),
                match.getFoundItem().getImageUrl(),

                match.getSimilarityScore(),
                match.getMatchLevel(),
                match.getStatus(),
                match.getCreatedAt()
        );
    }
}
