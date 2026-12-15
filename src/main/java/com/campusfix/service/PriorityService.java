package com.campusfix.service;

import com.campusfix.model.Category;
import com.campusfix.model.ComplaintPriority;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Transparent Rule-Based Priority Scoring Engine.
 * Evaluates priority using Category severity weight + student urgency + safety keywords.
 */
@Service
public class PriorityService {

    private static final List<String> CRITICAL_KEYWORDS = List.of(
            "spark", "sparking", "short circuit", "shock", "smoke", "fire",
            "flood", "flooding", "burst", "live wire", "exposed wire", "gas"
    );

    private static final List<String> HIGH_KEYWORDS = List.of(
            "leak", "leaking", "broken", "no power", "blackout", "dead",
            "exam", "lab down", "urgent", "unsafe", "sharp", "outage"
    );

    public PriorityAssessment assess(Category category, ComplaintPriority requestedPriority, String title, String description) {
        int baseWeight = category != null ? Math.max(1, Math.min(4, category.getDefaultSeverityWeight())) : 2;
        int score = baseWeight * 15; // 15..60

        int requestedBoost = switch (requestedPriority != null ? requestedPriority : ComplaintPriority.MEDIUM) {
            case LOW -> 5;
            case MEDIUM -> 15;
            case HIGH -> 25;
            case CRITICAL -> 35;
        };
        score += requestedBoost;

        String combined = ((title != null ? title : "") + " " + (description != null ? description : ""))
                .toLowerCase(Locale.ROOT);

        boolean hasCriticalCue = CRITICAL_KEYWORDS.stream().anyMatch(combined::contains);
        boolean hasHighCue = HIGH_KEYWORDS.stream().anyMatch(combined::contains);

        if (hasCriticalCue) {
            score += 20;
        } else if (hasHighCue) {
            score += 10;
        }

        score = Math.min(100, Math.max(10, score));

        ComplaintPriority calculated;
        if (score >= 85) {
            calculated = ComplaintPriority.CRITICAL;
        } else if (score >= 65) {
            calculated = ComplaintPriority.HIGH;
        } else if (score >= 40) {
            calculated = ComplaintPriority.MEDIUM;
        } else {
            calculated = ComplaintPriority.LOW;
        }

        return new PriorityAssessment(calculated, score);
    }

    public record PriorityAssessment(ComplaintPriority priority, int score) {}
}
