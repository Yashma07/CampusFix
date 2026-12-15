package com.campusfix.service;

import com.campusfix.model.*;
import com.campusfix.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ComplaintService {

    public static final List<String> CAMPUS_BUILDINGS = List.of(
            "Academic Block A",
            "ISE & CSE Block B",
            "Science & Labs Block C",
            "Central Library",
            "Hostel & Washroom Wing",
            "Sports & Cafeteria"
    );

    private final ComplaintRepository complaintRepository;
    private final CategoryRepository categoryRepository;
    private final StaffRepository staffRepository;
    private final AssignmentRepository assignmentRepository;
    private final ComplaintHistoryRepository historyRepository;
    private final NotificationRepository notificationRepository;
    private final PriorityService priorityService;
    private final FileStorageService fileStorageService;

    public ComplaintService(ComplaintRepository complaintRepository,
                            CategoryRepository categoryRepository,
                            StaffRepository staffRepository,
                            AssignmentRepository assignmentRepository,
                            ComplaintHistoryRepository historyRepository,
                            NotificationRepository notificationRepository,
                            PriorityService priorityService,
                            FileStorageService fileStorageService) {
        this.complaintRepository = complaintRepository;
        this.categoryRepository = categoryRepository;
        this.staffRepository = staffRepository;
        this.assignmentRepository = assignmentRepository;
        this.historyRepository = historyRepository;
        this.notificationRepository = notificationRepository;
        this.priorityService = priorityService;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public Complaint submitComplaint(Student student,
                                     Long categoryId,
                                     String title,
                                     String description,
                                     String building,
                                     String roomNumber,
                                     ComplaintPriority requestedPriority,
                                     MultipartFile imageFile) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Selected category does not exist."));

        PriorityService.PriorityAssessment assessment =
                priorityService.assess(category, requestedPriority, title, description);

        String storedImagePath = fileStorageService.storeComplaintImage(imageFile);

        Complaint complaint = new Complaint();
        complaint.setTicketCode(generateTicketCode());
        complaint.setStudent(student);
        complaint.setCategory(category);
        complaint.setTitle(title.trim());
        complaint.setDescription(description.trim());
        complaint.setBuilding(building.trim());
        complaint.setRoomNumber(roomNumber.trim().toUpperCase());
        complaint.setPriority(assessment.priority());
        complaint.setPriorityScore(assessment.score());
        complaint.setStatus(ComplaintStatus.SUBMITTED);
        complaint.setImagePath(storedImagePath);

        complaint = complaintRepository.save(complaint);

        recordHistory(complaint, null, ComplaintStatus.SUBMITTED, student.getUser(),
                "Complaint submitted (Priority: " + assessment.priority().getDisplayName() + ", Score: " + assessment.score() + "/100).");

        createNotification(student.getUser(), complaint,
                "Complaint Logged: " + complaint.getTicketCode(),
                "Your issue \"" + complaint.getTitle() + "\" was logged with " + assessment.priority().getDisplayName() + " priority.");

        return complaint;
    }

    @Transactional
    public void assignComplaint(Long complaintId, Long staffId, User adminUser, String notes) {
        Complaint complaint = getComplaintById(complaintId);
        Staff staff = staffRepository.findById(staffId)
                .orElseThrow(() -> new IllegalArgumentException("Selected staff member not found."));

        // Deactivate any previous active assignment
        assignmentRepository.findByComplaintIdAndActiveTrue(complaintId).ifPresent(prev -> {
            prev.setActive(false);
            assignmentRepository.save(prev);
        });

        Assignment assignment = new Assignment();
        assignment.setComplaint(complaint);
        assignment.setStaff(staff);
        assignment.setAssignedBy(adminUser);
        assignment.setNotes(notes != null && !notes.isBlank() ? notes.trim() : "Assigned for inspection and resolution.");
        assignment.setActive(true);
        assignmentRepository.save(assignment);

        ComplaintStatus oldStatus = complaint.getStatus();
        complaint.setStatus(ComplaintStatus.ASSIGNED);
        complaintRepository.save(complaint);

        recordHistory(complaint, oldStatus, ComplaintStatus.ASSIGNED, adminUser,
                "Assigned to " + staff.getUser().getFullName() + " (" + staff.getSpecialization() + ").");

        createNotification(staff.getUser(), complaint,
                "New Task Assigned: " + complaint.getTicketCode(),
                "Assigned \"" + complaint.getTitle() + "\" in " + complaint.getBuilding() + " (" + complaint.getRoomNumber() + ").");

        createNotification(complaint.getStudent().getUser(), complaint,
                "Staff Assigned to " + complaint.getTicketCode(),
                "Your complaint has been assigned to " + staff.getUser().getFullName() + ".");
    }

    @Transactional
    public void updateStatus(Long complaintId, ComplaintStatus newStatus, User actor, String resolutionNotes) {
        Complaint complaint = getComplaintById(complaintId);
        ComplaintStatus oldStatus = complaint.getStatus();

        if (!isValidTransition(oldStatus, newStatus)) {
            throw new IllegalArgumentException("Cannot transition status from " + oldStatus.getDisplayName() + " to " + newStatus.getDisplayName() + ".");
        }

        complaint.setStatus(newStatus);
        if (resolutionNotes != null && !resolutionNotes.isBlank()) {
            complaint.setResolutionNotes(resolutionNotes.trim());
        }
        if (newStatus == ComplaintStatus.RESOLVED) {
            complaint.setResolvedAt(LocalDateTime.now());
            assignmentRepository.findByComplaintIdAndActiveTrue(complaintId).ifPresent(a -> {
                a.setActive(false);
                assignmentRepository.save(a);
            });
        } else if (newStatus == ComplaintStatus.REJECTED) {
            assignmentRepository.findByComplaintIdAndActiveTrue(complaintId).ifPresent(a -> {
                a.setActive(false);
                assignmentRepository.save(a);
            });
        }
        complaintRepository.save(complaint);

        String remarks = (resolutionNotes != null && !resolutionNotes.isBlank())
                ? resolutionNotes.trim()
                : "Status updated to " + newStatus.getDisplayName() + ".";
        recordHistory(complaint, oldStatus, newStatus, actor, remarks);

        createNotification(complaint.getStudent().getUser(), complaint,
                "Status Update: " + complaint.getTicketCode(),
                "Your complaint is now " + newStatus.getDisplayName() + ". " + remarks);
    }

    @Transactional
    public void updatePriority(Long complaintId, ComplaintPriority newPriority, User adminUser) {
        Complaint complaint = getComplaintById(complaintId);
        ComplaintPriority oldPriority = complaint.getPriority();
        complaint.setPriority(newPriority);
        complaint.setPriorityScore(switch (newPriority) {
            case LOW -> 25;
            case MEDIUM -> 55;
            case HIGH -> 78;
            case CRITICAL -> 95;
        });
        complaintRepository.save(complaint);

        recordHistory(complaint, complaint.getStatus(), complaint.getStatus(), adminUser,
                "Priority adjusted from " + oldPriority.getDisplayName() + " to " + newPriority.getDisplayName() + ".");
    }

    public boolean isValidTransition(ComplaintStatus from, ComplaintStatus to) {
        if (from == to) return true;
        return switch (from) {
            case SUBMITTED -> to == ComplaintStatus.UNDER_REVIEW || to == ComplaintStatus.ASSIGNED || to == ComplaintStatus.REJECTED;
            case UNDER_REVIEW -> to == ComplaintStatus.ASSIGNED || to == ComplaintStatus.IN_PROGRESS || to == ComplaintStatus.REJECTED;
            case ASSIGNED -> to == ComplaintStatus.IN_PROGRESS || to == ComplaintStatus.RESOLVED || to == ComplaintStatus.REJECTED;
            case IN_PROGRESS -> to == ComplaintStatus.RESOLVED || to == ComplaintStatus.REJECTED || to == ComplaintStatus.ASSIGNED;
            case RESOLVED, REJECTED -> false;
        };
    }

    public List<Complaint> filterAndSort(String q, Long categoryId, String building,
                                         ComplaintStatus status, ComplaintPriority priority, String sort) {
        List<Complaint> results = complaintRepository.searchComplaints(q, categoryId, building, status, priority);
        List<Complaint> mutable = new ArrayList<>(results);
        if ("priority".equalsIgnoreCase(sort)) {
            mutable.sort(Comparator.comparingInt(Complaint::getPriorityScore).reversed()
                    .thenComparing(Complaint::getCreatedAt, Comparator.reverseOrder()));
        } else if ("oldest".equalsIgnoreCase(sort)) {
            mutable.sort(Comparator.comparing(Complaint::getCreatedAt));
        }
        return mutable;
    }

    public List<Complaint> getStudentComplaints(Long studentId, String q, ComplaintStatus status, String sort) {
        List<Complaint> items = new ArrayList<>(complaintRepository.findByStudentIdOrderByCreatedAtDesc(studentId));
        if (q != null && !q.isBlank()) {
            String needle = q.trim().toLowerCase(Locale.ROOT);
            items.removeIf(c -> !(c.getTitle().toLowerCase(Locale.ROOT).contains(needle)
                    || c.getTicketCode().toLowerCase(Locale.ROOT).contains(needle)
                    || c.getBuilding().toLowerCase(Locale.ROOT).contains(needle)));
        }
        if (status != null) {
            items.removeIf(c -> c.getStatus() != status);
        }
        if ("priority".equalsIgnoreCase(sort)) {
            items.sort(Comparator.comparingInt(Complaint::getPriorityScore).reversed());
        } else if ("oldest".equalsIgnoreCase(sort)) {
            items.sort(Comparator.comparing(Complaint::getCreatedAt));
        }
        return items;
    }

    public Complaint getComplaintById(Long id) {
        return complaintRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Complaint not found with ID: " + id));
    }

    public Optional<Assignment> getActiveAssignment(Long complaintId) {
        return assignmentRepository.findByComplaintIdAndActiveTrue(complaintId);
    }

    public List<Assignment> getAssignmentHistory(Long complaintId) {
        return assignmentRepository.findByComplaintIdOrderByAssignedAtDesc(complaintId);
    }

    public List<Assignment> getAssignmentsForStaff(Long staffId) {
        return assignmentRepository.findActiveByStaffId(staffId);
    }

    public List<Assignment> getAllAssignmentsForStaff(Long staffId) {
        return assignmentRepository.findAllByStaffId(staffId);
    }

    public List<ComplaintHistory> getComplaintHistory(Long complaintId) {
        return historyRepository.findByComplaintIdOrderByChangedAtAsc(complaintId);
    }

    public List<Category> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc();
    }

    public List<Notification> getNotificationsForUser(Long userId) {
        return notificationRepository.findTop10ByUserIdOrderByCreatedAtDesc(userId);
    }

    public long getUnreadNotificationCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markNotificationsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndReadFalse(userId);
        unread.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unread);
    }

    private void recordHistory(Complaint c, ComplaintStatus oldS, ComplaintStatus newS, User by, String remarks) {
        ComplaintHistory h = new ComplaintHistory();
        h.setComplaint(c);
        h.setOldStatus(oldS);
        h.setNewStatus(newS);
        h.setChangedBy(by);
        h.setRemarks(remarks);
        historyRepository.save(h);
    }

    private void createNotification(User user, Complaint c, String title, String message) {
        Notification n = new Notification();
        n.setUser(user);
        n.setComplaint(c);
        n.setTitle(title);
        n.setMessage(message);
        n.setRead(false);
        notificationRepository.save(n);
    }

    private String generateTicketCode() {
        String suffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT);
        long count = complaintRepository.count() + 1001;
        return "CF-2026-" + count + "-" + suffix;
    }
}
