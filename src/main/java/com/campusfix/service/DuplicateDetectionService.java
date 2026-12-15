package com.campusfix.service;

import com.campusfix.model.Complaint;
import com.campusfix.repository.ComplaintRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class DuplicateDetectionService {

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "near", "from", "that", "this", "have",
            "been", "was", "were", "are", "not", "room", "block", "floor", "issue",
            "problem", "campus", "please", "fix"
    );

    private final ComplaintRepository complaintRepository;

    public DuplicateDetectionService(ComplaintRepository complaintRepository) {
        this.complaintRepository = complaintRepository;
    }

    public List<DuplicateCandidate> findPotentialDuplicates(Long categoryId, String building, String roomNumber, String title, String description) {
        if (categoryId == null || building == null || building.isBlank()) {
            return List.of();
        }

        List<Complaint> openCandidates = complaintRepository.findOpenByCategoryAndBuilding(categoryId, building.trim());
        Set<String> inputTokens = tokenize(title + " " + description);

        List<DuplicateCandidate> matches = new ArrayList<>();
        for (Complaint existing : openCandidates) {
            int score = 35; // Same category + same building base score
            List<String> reasons = new ArrayList<>();
            reasons.add("Same category & building");

            if (roomNumber != null && !roomNumber.isBlank() &&
                existing.getRoomNumber().equalsIgnoreCase(roomNumber.trim())) {
                score += 30;
                reasons.add("Same room (" + existing.getRoomNumber() + ")");
            }

            Set<String> existingTokens = tokenize(existing.getTitle() + " " + existing.getDescription());
            double jaccard = jaccard(inputTokens, existingTokens);
            int kwScore = (int) Math.round(jaccard * 35);
            if (kwScore > 0) {
                score += kwScore;
                reasons.add("Similar keywords");
            }

            if (score >= 45) {
                matches.add(new DuplicateCandidate(
                        existing.getId(),
                        existing.getTicketCode(),
                        existing.getTitle(),
                        existing.getBuilding(),
                        existing.getRoomNumber(),
                        existing.getStatus().getDisplayName(),
                        Math.min(100, score),
                        String.join(" • ", reasons)
                ));
            }
        }

        matches.sort(Comparator.comparingInt(DuplicateCandidate::similarityPercent).reversed());
        return matches.stream().limit(4).toList();
    }

    private Set<String> tokenize(String text) {
        if (text == null) return Set.of();
        return Arrays.stream(text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ").split("\\s+"))
                .filter(t -> t.length() >= 3 && !STOP_WORDS.contains(t))
                .collect(Collectors.toSet());
    }

    private double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        long intersection = a.stream().filter(b::contains).count();
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return union.isEmpty() ? 0.0 : (double) intersection / union.size();
    }

    public record DuplicateCandidate(
            Long id,
            String ticketCode,
            String title,
            String building,
            String roomNumber,
            String status,
            int similarityPercent,
            String reason
    ) {}
}
