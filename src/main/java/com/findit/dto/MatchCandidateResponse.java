
package com.findit.dto;

public class MatchCandidateResponse {

    private Long lostItemId;
    private Long foundItemId;
    private int similarityScore;

    public MatchCandidateResponse(
            Long lostItemId,
            Long foundItemId,
            int similarityScore) {

        this.lostItemId = lostItemId;
        this.foundItemId = foundItemId;
        this.similarityScore = similarityScore;
    }

    public Long getLostItemId() {
        return lostItemId;
    }

    public Long getFoundItemId() {
        return foundItemId;
    }

    public int getSimilarityScore() {
        return similarityScore;
    }
}
