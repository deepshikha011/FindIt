
package com.findit.service;

import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class SimilarityService {

    public double calculateCosineSimilarity(
            List<Double> vectorA,
            List<Double> vectorB) {

        if (vectorA == null || vectorB == null ||
                vectorA.isEmpty() || vectorB.isEmpty()) {

            throw new IllegalArgumentException(
                    "Embedding vectors cannot be empty");
        }

        if (vectorA.size() != vectorB.size()) {
            throw new IllegalArgumentException(
                    "Embedding dimensions must be equal");
        }

        double dotProduct = 0.0;
        double magnitudeA = 0.0;
        double magnitudeB = 0.0;

        for (int i = 0; i < vectorA.size(); i++) {

            double a = vectorA.get(i);
            double b = vectorB.get(i);

            dotProduct += a * b;
            magnitudeA += a * a;
            magnitudeB += b * b;
        }

        if (magnitudeA == 0 || magnitudeB == 0) {
            throw new IllegalArgumentException(
                    "Embedding vectors cannot have zero magnitude");
        }

        return dotProduct /
                (Math.sqrt(magnitudeA) * Math.sqrt(magnitudeB));
    }
}
