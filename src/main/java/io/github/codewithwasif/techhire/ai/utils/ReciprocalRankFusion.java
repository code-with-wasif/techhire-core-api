package io.github.codewithwasif.techhire.ai.utils;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;

public class ReciprocalRankFusion {

    private static final double DEFAULT_K = 60.0;

    public record ScoredResult<T>(T item, double rrfScore) {}

    public static <T, ID> List<ScoredResult<T>> fuse(
            List<T> listA,
            List<T> listB,
            Function<T, ID> idExtractor,
            int topK
    ) {
        Map<ID, Double> scoreMap = new HashMap<>();
        Map<ID, T> itemLookup = new HashMap<>();

        for (int i = 0; i < listA.size(); i++) {
            T item = listA.get(i);
            ID id = idExtractor.apply(item);
            itemLookup.putIfAbsent(id, item);

            double score = 1.0 / (DEFAULT_K + (i + 1));
            scoreMap.put(id, scoreMap.getOrDefault(id, 0.0) + score);
        }

        for (int i = 0; i < listB.size(); i++) {
            T item = listB.get(i);
            ID id = idExtractor.apply(item);
            itemLookup.putIfAbsent(id, item);

            double score = 1.0 / (DEFAULT_K + (i + 1));
            scoreMap.put(id, scoreMap.getOrDefault(id, 0.0) + score);
        }

        return scoreMap.entrySet().stream()
                .sorted(Map.Entry.<ID, Double>comparingByValue().reversed())
                .limit(topK)
                .map(entry -> new ScoredResult<>(itemLookup.get(entry.getKey()), entry.getValue()))
                .toList();
    }
}
