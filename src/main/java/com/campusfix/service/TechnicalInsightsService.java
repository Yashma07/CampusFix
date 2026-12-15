package com.campusfix.service;

import com.campusfix.model.Complaint;
import com.campusfix.model.ComplaintStatus;
import com.campusfix.repository.ComplaintRepository;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Educational Academic Concepts Demonstration Service.
 * Demonstrates Java OOP, Searching, Sorting, Hash-Based Lookup, Indexing,
 * Client-Server Flow, and State Transitions on live Complaint records.
 *
 * NOTE: These in-memory Java demonstrations are strictly educational and do NOT
 * replace Spring Data JPA / Hibernate or MySQL InnoDB's native B+Tree engine.
 */
@Service
public class TechnicalInsightsService {

    private final ComplaintRepository complaintRepository;

    public TechnicalInsightsService(ComplaintRepository complaintRepository) {
        this.complaintRepository = complaintRepository;
    }

    public InsightsReport generateInsights(String searchTicket, String sortField) {
        List<Complaint> records = complaintRepository.findAllByOrderByCreatedAtDesc();
        List<TicketRecord> dataset = records.stream()
                .map(c -> new TicketRecord(
                        c.getTicketCode(),
                        c.getTitle(),
                        c.getBuilding(),
                        c.getPriorityScore(),
                        c.getStatus().getDisplayName()
                ))
                .toList();

        String target = (searchTicket != null && !searchTicket.isBlank())
                ? searchTicket.trim().toUpperCase(Locale.ROOT)
                : (!dataset.isEmpty() ? dataset.get(0).ticketCode() : "CF-2026-1001");

        // 1. Linear Search O(n)
        SearchResult linearResult = runLinearSearch(dataset, target);

        // 2. Binary Search on Sorted Ticket Codes O(log n)
        List<TicketRecord> sortedByTicket = new ArrayList<>(dataset);
        sortedByTicket.sort(Comparator.comparing(TicketRecord::ticketCode));
        SearchResult binaryResult = runBinarySearch(sortedByTicket, target);

        // 3. Instrumented QuickSort / InsertionSort Comparison
        SortResult sortResult = runQuickSortDemo(dataset, sortField != null ? sortField : "priorityScore");

        // 4. Hash-Based Lookup Table (M = 7 buckets, Separate Chaining)
        HashDemoResult hashResult = runHashTableDemo(dataset, target, 7);

        // 5. Status Transition Graph
        Map<String, List<String>> stateTransitions = new LinkedHashMap<>();
        for (ComplaintStatus st : ComplaintStatus.values()) {
            List<String> next = switch (st) {
                case SUBMITTED -> List.of("UNDER_REVIEW", "ASSIGNED", "REJECTED");
                case UNDER_REVIEW -> List.of("ASSIGNED", "IN_PROGRESS", "REJECTED");
                case ASSIGNED -> List.of("IN_PROGRESS", "RESOLVED", "REJECTED");
                case IN_PROGRESS -> List.of("RESOLVED", "REJECTED", "ASSIGNED");
                case RESOLVED, REJECTED -> List.of("Terminal State");
            };
            stateTransitions.put(st.name(), next);
        }

        return new InsightsReport(dataset, target, linearResult, binaryResult, sortResult, hashResult, stateTransitions);
    }

    private SearchResult runLinearSearch(List<TicketRecord> data, String target) {
        List<String> trace = new ArrayList<>();
        TicketRecord found = null;
        int steps = 0;
        for (int i = 0; i < data.size(); i++) {
            steps++;
            TicketRecord r = data.get(i);
            boolean hit = r.ticketCode().equalsIgnoreCase(target);
            trace.add("Step " + steps + ": Checked index [" + i + "] -> " + r.ticketCode() + (hit ? " (MATCH)" : " (skip)"));
            if (hit) {
                found = r;
                break;
            }
        }
        return new SearchResult("Linear Search O(n)", target, steps, found != null, trace);
    }

    private SearchResult runBinarySearch(List<TicketRecord> sorted, String target) {
        List<String> trace = new ArrayList<>();
        int low = 0, high = sorted.size() - 1, steps = 0;
        TicketRecord found = null;

        while (low <= high) {
            steps++;
            int mid = (low + high) >>> 1;
            TicketRecord midRec = sorted.get(mid);
            int cmp = target.compareToIgnoreCase(midRec.ticketCode());
            trace.add("Probe " + steps + ": [low=" + low + ", mid=" + mid + ", high=" + high + "] -> " + midRec.ticketCode() +
                    (cmp == 0 ? " (MATCH)" : (cmp < 0 ? " (go left)" : " (go right)")));
            if (cmp == 0) {
                found = midRec;
                break;
            } else if (cmp < 0) {
                high = mid - 1;
            } else {
                low = mid + 1;
            }
        }
        return new SearchResult("Binary Search O(log n)", target, steps, found != null, trace);
    }

    private SortResult runQuickSortDemo(List<TicketRecord> input, String sortField) {
        List<TicketRecord> arr = new ArrayList<>(input);
        int[] counters = {0, 0}; // [comparisons, swaps]
        quickSort(arr, 0, arr.size() - 1, sortField, counters);
        return new SortResult("QuickSort O(n log n) avg", sortField, arr.size(), counters[0], counters[1], arr);
    }

    private void quickSort(List<TicketRecord> arr, int low, int high, String field, int[] counters) {
        if (low < high) {
            int p = partition(arr, low, high, field, counters);
            quickSort(arr, low, p - 1, field, counters);
            quickSort(arr, p + 1, high, field, counters);
        }
    }

    private int partition(List<TicketRecord> arr, int low, int high, String field, int[] counters) {
        TicketRecord pivot = arr.get(high);
        int i = low - 1;
        for (int j = low; j < high; j++) {
            counters[0]++;
            if (compareRecords(arr.get(j), pivot, field) <= 0) {
                i++;
                Collections.swap(arr, i, j);
                counters[1]++;
            }
        }
        Collections.swap(arr, i + 1, high);
        counters[1]++;
        return i + 1;
    }

    private int compareRecords(TicketRecord a, TicketRecord b, String field) {
        return switch (field) {
            case "title" -> a.title().compareToIgnoreCase(b.title());
            case "ticketCode" -> a.ticketCode().compareToIgnoreCase(b.ticketCode());
            default -> Integer.compare(b.priorityScore(), a.priorityScore()); // Highest priority first
        };
    }

    private HashDemoResult runHashTableDemo(List<TicketRecord> data, String target, int bucketsCount) {
        List<List<TicketRecord>> buckets = new ArrayList<>();
        for (int i = 0; i < bucketsCount; i++) {
            buckets.add(new ArrayList<>());
        }
        for (TicketRecord rec : data) {
            int idx = Math.abs(rec.ticketCode().hashCode()) % bucketsCount;
            buckets.get(idx).add(rec);
        }
        int targetBucket = Math.abs(target.hashCode()) % bucketsCount;
        int chainChecks = 0;
        boolean found = false;
        for (TicketRecord rec : buckets.get(targetBucket)) {
            chainChecks++;
            if (rec.ticketCode().equalsIgnoreCase(target)) {
                found = true;
                break;
            }
        }
        return new HashDemoResult(bucketsCount, targetBucket, chainChecks, found, buckets);
    }

    public record TicketRecord(String ticketCode, String title, String building, int priorityScore, String status) {}
    public record SearchResult(String algorithm, String target, int comparisons, boolean found, List<String> trace) {}
    public record SortResult(String algorithm, String sortField, int count, int comparisons, int swaps, List<TicketRecord> sortedRecords) {}
    public record HashDemoResult(int bucketCount, int targetBucket, int chainChecks, boolean found, List<List<TicketRecord>> buckets) {}
    public record InsightsReport(
            List<TicketRecord> dataset,
            String targetTicket,
            SearchResult linearSearch,
            SearchResult binarySearch,
            SortResult sortResult,
            HashDemoResult hashDemo,
            Map<String, List<String>> stateTransitions
    ) {}
}
