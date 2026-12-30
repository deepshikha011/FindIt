
package com.findit.dto;

import java.time.LocalDateTime;

import com.findit.enums.MatchLevel;
import com.findit.enums.MatchStatus;

public class MatchResponse {

    private Long id;
    private Long lostItemId;
    private String lostItemName;
    private String lostItemImageUrl;

    private Long foundItemId;
    private String foundItemName;
    private String foundItemImageUrl;

    private int similarityScore;
    private MatchLevel matchLevel;
    private MatchStatus status;
    private LocalDateTime createdAt;

    public MatchResponse(
            Long id,
            Long lostItemId,
            String lostItemName,
            String lostItemImageUrl,
            Long foundItemId,
            String foundItemName,
            String foundItemImageUrl,
            int similarityScore,
            MatchLevel matchLevel,
            MatchStatus status,
            LocalDateTime createdAt) {

        this.id = id;
        this.lostItemId = lostItemId;
        this.lostItemName = lostItemName;
        this.lostItemImageUrl = lostItemImageUrl;
        this.foundItemId = foundItemId;
        this.foundItemName = foundItemName;
        this.foundItemImageUrl = foundItemImageUrl;
        this.similarityScore = similarityScore;
        this.matchLevel = matchLevel;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getLostItemId() {
        return lostItemId;
    }

    public String getLostItemName() {
        return lostItemName;
    }

    public String getLostItemImageUrl() {
        return lostItemImageUrl;
    }

    public Long getFoundItemId() {
        return foundItemId;
    }

    public String getFoundItemName() {
        return foundItemName;
    }

    public String getFoundItemImageUrl() {
        return foundItemImageUrl;
    }

    public int getSimilarityScore() {
        return similarityScore;
    }

    public MatchLevel getMatchLevel() {
        return matchLevel;
    }

    public MatchStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
