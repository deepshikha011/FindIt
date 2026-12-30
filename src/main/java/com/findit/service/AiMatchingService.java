
package com.findit.service;

import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.findit.entity.FoundItem;
import com.findit.entity.LostItem;

@Service
public class AiMatchingService {

    private static final String MATCHING_TASK = "text-matching";

    private final JinaEmbeddingService jinaEmbeddingService;
    private final SimilarityService similarityService;

    public AiMatchingService(
            JinaEmbeddingService jinaEmbeddingService,
            SimilarityService similarityService) {

        this.jinaEmbeddingService = jinaEmbeddingService;
        this.similarityService = similarityService;
    }

    public AiSimilarityResult compareItems(
            LostItem lostItem,
            FoundItem foundItem) {

        if (lostItem == null || foundItem == null) {
            throw new IllegalArgumentException(
                    "Lost item and found item cannot be null");
        }

        // Build item descriptions
        String lostText = buildItemDescription(
                lostItem.getItemName(),
                lostItem.getDescription(),
                lostItem.getCategory(),
                lostItem.getColour(),
                lostItem.getBrand()
        );

        String foundText = buildItemDescription(
                foundItem.getItemName(),
                foundItem.getDescription(),
                foundItem.getCategory(),
                foundItem.getColour(),
                foundItem.getBrand()
        );

        // Generate text embeddings
        List<Double> lostTextEmbedding =
                jinaEmbeddingService.generateTextEmbedding(
                        lostText, MATCHING_TASK);

        List<Double> foundTextEmbedding =
                jinaEmbeddingService.generateTextEmbedding(
                        foundText, MATCHING_TASK);

        // Calculate description similarity
        double textSimilarity =
                similarityService.calculateCosineSimilarity(
                        lostTextEmbedding,
                        foundTextEmbedding
                );

        Double imageSimilarity = null;
        Double crossModalSimilarity = null;
        double overallSimilarity;

        String lostImage = lostItem.getImageUrl();
        String foundImage = foundItem.getImageUrl();

        // Case 1: Both items have images
        if (hasValue(lostImage) && hasValue(foundImage)) {

            List<Double> lostImageEmbedding =
                    jinaEmbeddingService.generateImageEmbedding(
                            lostImage, MATCHING_TASK);

            List<Double> foundImageEmbedding =
                    jinaEmbeddingService.generateImageEmbedding(
                            foundImage, MATCHING_TASK);

            imageSimilarity =
                    similarityService.calculateCosineSimilarity(
                            lostImageEmbedding,
                            foundImageEmbedding
                    );

            overallSimilarity =
                    (textSimilarity * 0.60)
                    + (imageSimilarity * 0.40);
        }

        // Case 2: Only the lost item has an image
        else if (hasValue(lostImage)) {

            List<Double> lostImageEmbedding =
                    jinaEmbeddingService.generateImageEmbedding(
                            lostImage, MATCHING_TASK);

            crossModalSimilarity =
                    similarityService.calculateCosineSimilarity(
                            lostImageEmbedding,
                            foundTextEmbedding
                    );

            overallSimilarity =
                    (textSimilarity * 0.70)
                    + (crossModalSimilarity * 0.30);
        }

        // Case 3: Only the found item has an image
        else if (hasValue(foundImage)) {

            List<Double> foundImageEmbedding =
                    jinaEmbeddingService.generateImageEmbedding(
                            foundImage, MATCHING_TASK);

            crossModalSimilarity =
                    similarityService.calculateCosineSimilarity(
                            lostTextEmbedding,
                            foundImageEmbedding
                    );

            overallSimilarity =
                    (textSimilarity * 0.70)
                    + (crossModalSimilarity * 0.30);
        }

        // Case 4: Neither item has an image
        else {
            overallSimilarity = textSimilarity;
        }

        return new AiSimilarityResult(
                normalize(textSimilarity),
                imageSimilarity == null
                        ? null : normalize(imageSimilarity),
                crossModalSimilarity == null
                        ? null : normalize(crossModalSimilarity),
                normalize(overallSimilarity)
        );
    }

    private String buildItemDescription(
            String itemName,
            String description,
            String category,
            String colour,
            String brand) {

        return Stream.of(
                "Item: " + safe(itemName),
                "Description: " + safe(description),
                "Category: " + safe(category),
                "Colour: " + safe(colour),
                "Brand: " + safe(brand)
        ).reduce((a, b) -> a + ". " + b)
         .orElse("");
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean hasValue(String value) {
        return value != null && !value.isBlank();
    }

    private double normalize(double similarity) {
        return Math.max(0.0, Math.min(1.0, similarity));
    }

    public record AiSimilarityResult(
            double textSimilarity,
            Double imageSimilarity,
            Double crossModalSimilarity,
            double overallSimilarity
    ) {
    }
}
