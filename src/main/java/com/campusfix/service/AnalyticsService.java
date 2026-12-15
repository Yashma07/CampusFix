package com.campusfix.service;

import com.campusfix.model.Complaint;
import com.campusfix.model.ComplaintPriority;
import com.campusfix.model.ComplaintStatus;
import com.campusfix.repository.ComplaintRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;

@Service
public class AnalyticsService {

    private final ComplaintRepository complaintRepository;

    public AnalyticsService(ComplaintRepository complaintRepository) {
        this.complaintRepository = complaintRepository;
    }

    public DashboardMetrics getDashboardMetrics() {
        long total = complaintRepository.count();
        long pending = complaintRepository.countByStatusIn(List.of(
                ComplaintStatus.SUBMITTED,
                ComplaintStatus.UNDER_REVIEW,
                ComplaintStatus.ASSIGNED,
                ComplaintStatus.IN_PROGRESS
        ));
        long resolved = complaintRepository.countByStatus(ComplaintStatus.RESOLVED);
        long highPriority = complaintRepository.countByPriorityInAndStatusNotIn(
                List.of(ComplaintPriority.HIGH, ComplaintPriority.CRITICAL),
                List.of(ComplaintStatus.RESOLVED, ComplaintStatus.REJECTED)
        );

        double avgHours = calculateAverageResolutionHours();

        List<ChartPoint> byCategory = complaintRepository.countGroupedByCategory().stream()
                .map(row -> new ChartPoint((String) row[0], ((Number) row[1]).longValue()))
                .toList();

        List<ChartPoint> byBuilding = complaintRepository.countGroupedByBuilding().stream()
                .map(row -> new ChartPoint((String) row[0], ((Number) row[1]).longValue()))
                .toList();

        return new DashboardMetrics(total, pending, resolved, highPriority, avgHours, byCategory, byBuilding);
    }

    public double calculateAverageResolutionHours() {
        List<Complaint> resolved = complaintRepository.findResolvedWithTimestamps();
        if (resolved.isEmpty()) {
            return 0.0;
        }
        double totalHours = 0.0;
        for (Complaint c : resolved) {
            long mins = Math.max(1, Duration.between(c.getCreatedAt(), c.getResolvedAt()).toMinutes());
            totalHours += mins / 60.0;
        }
        return Math.round((totalHours / resolved.size()) * 10.0) / 10.0;
    }

    public List<BuildingMapSummary> getCampusMapSummary() {
        List<Complaint> all = complaintRepository.findAll();
        Map<String, List<Complaint>> grouped = new LinkedHashMap<>();
        for (String b : ComplaintService.CAMPUS_BUILDINGS) {
            grouped.put(b, new ArrayList<>());
        }
        for (Complaint c : all) {
            grouped.computeIfAbsent(c.getBuilding(), k -> new ArrayList<>()).add(c);
        }

        List<BuildingMapSummary> summaries = new ArrayList<>();
        for (Map.Entry<String, List<Complaint>> entry : grouped.entrySet()) {
            List<Complaint> list = entry.getValue();
            long openCount = list.stream()
                    .filter(c -> c.getStatus() != ComplaintStatus.RESOLVED && c.getStatus() != ComplaintStatus.REJECTED)
                    .count();
            long urgentCount = list.stream()
                    .filter(c -> (c.getPriority() == ComplaintPriority.HIGH || c.getPriority() == ComplaintPriority.CRITICAL)
                            && c.getStatus() != ComplaintStatus.RESOLVED && c.getStatus() != ComplaintStatus.REJECTED)
                    .count();
            List<String> rooms = list.stream()
                    .filter(c -> c.getStatus() != ComplaintStatus.RESOLVED && c.getStatus() != ComplaintStatus.REJECTED)
                    .map(c -> c.getRoomNumber() + " (" + c.getPriority().getDisplayName() + ")")
                    .distinct()
                    .limit(4)
                    .toList();
            summaries.add(new BuildingMapSummary(entry.getKey(), list.size(), openCount, urgentCount, rooms));
        }
        return summaries;
    }

    public record ChartPoint(String label, long count) {}

    public record DashboardMetrics(
            long totalComplaints,
            long pendingComplaints,
            long resolvedComplaints,
            long highPriorityOpen,
            double avgResolutionHours,
            List<ChartPoint> byCategory,
            List<ChartPoint> byBuilding
    ) {}

    public record BuildingMapSummary(
            String buildingName,
            long totalCount,
            long openCount,
            long urgentCount,
            List<String> activeRooms
    ) {}
}
