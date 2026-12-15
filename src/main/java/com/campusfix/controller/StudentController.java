package com.campusfix.controller;

import com.campusfix.model.*;
import com.campusfix.service.ComplaintService;
import com.campusfix.service.DuplicateDetectionService;
import com.campusfix.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class StudentController {

    private final UserService userService;
    private final ComplaintService complaintService;
    private final DuplicateDetectionService duplicateDetectionService;

    public StudentController(UserService userService,
                             ComplaintService complaintService,
                             DuplicateDetectionService duplicateDetectionService) {
        this.userService = userService;
        this.complaintService = complaintService;
        this.duplicateDetectionService = duplicateDetectionService;
    }

    @GetMapping("/student/dashboard")
    public String dashboard(Authentication auth, Model model) {
        Student student = userService.findStudentByEmail(auth.getName());
        List<Complaint> complaints = complaintService.getStudentComplaints(student.getId(), null, null, "newest");

        long pendingCount = complaints.stream()
                .filter(c -> c.getStatus() != ComplaintStatus.RESOLVED && c.getStatus() != ComplaintStatus.REJECTED)
                .count();
        long resolvedCount = complaints.stream()
                .filter(c -> c.getStatus() == ComplaintStatus.RESOLVED)
                .count();

        model.addAttribute("student", student);
        model.addAttribute("totalCount", complaints.size());
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("resolvedCount", resolvedCount);
        model.addAttribute("recentComplaints", complaints.stream().limit(5).toList());
        model.addAttribute("notifications", complaintService.getNotificationsForUser(student.getUser().getId()));
        model.addAttribute("unreadCount", complaintService.getUnreadNotificationCount(student.getUser().getId()));
        return "student/dashboard";
    }

    @GetMapping("/student/submit")
    public String submitForm(Authentication auth, Model model) {
        Student student = userService.findStudentByEmail(auth.getName());
        model.addAttribute("student", student);
        model.addAttribute("categories", complaintService.getActiveCategories());
        model.addAttribute("buildings", ComplaintService.CAMPUS_BUILDINGS);
        model.addAttribute("priorities", ComplaintPriority.values());
        return "student/submit";
    }

    @PostMapping("/student/submit")
    public String submitComplaint(Authentication auth,
                                  @RequestParam Long categoryId,
                                  @RequestParam String title,
                                  @RequestParam String description,
                                  @RequestParam String building,
                                  @RequestParam String roomNumber,
                                  @RequestParam(defaultValue = "MEDIUM") ComplaintPriority requestedPriority,
                                  @RequestParam(required = false) MultipartFile imageFile,
                                  RedirectAttributes redirectAttributes,
                                  Model model) {
        Student student = userService.findStudentByEmail(auth.getName());
        try {
            if (title == null || title.trim().length() < 5) {
                throw new IllegalArgumentException("Complaint title must be at least 5 characters.");
            }
            if (description == null || description.trim().length() < 12) {
                throw new IllegalArgumentException("Please provide a clear description (at least 12 characters).");
            }
            if (roomNumber == null || roomNumber.isBlank()) {
                throw new IllegalArgumentException("Please enter a room or location number.");
            }

            Complaint saved = complaintService.submitComplaint(
                    student, categoryId, title, description, building, roomNumber, requestedPriority, imageFile
            );
            redirectAttributes.addFlashAttribute("successMsg",
                    "Complaint " + saved.getTicketCode() + " submitted! Assigned Priority: " + saved.getPriority().getDisplayName());
            return "redirect:/complaints/" + saved.getId();
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMsg", ex.getMessage());
            model.addAttribute("student", student);
            model.addAttribute("categories", complaintService.getActiveCategories());
            model.addAttribute("buildings", ComplaintService.CAMPUS_BUILDINGS);
            model.addAttribute("priorities", ComplaintPriority.values());
            model.addAttribute("titleVal", title);
            model.addAttribute("descVal", description);
            model.addAttribute("buildingVal", building);
            model.addAttribute("roomVal", roomNumber);
            return "student/submit";
        }
    }

    @GetMapping("/student/complaints")
    public String myComplaints(Authentication auth,
                               @RequestParam(required = false) String q,
                               @RequestParam(required = false) ComplaintStatus status,
                               @RequestParam(defaultValue = "newest") String sort,
                               Model model) {
        Student student = userService.findStudentByEmail(auth.getName());
        List<Complaint> list = complaintService.getStudentComplaints(student.getId(), q, status, sort);

        model.addAttribute("student", student);
        model.addAttribute("complaints", list);
        model.addAttribute("q", q);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("statuses", ComplaintStatus.values());
        return "student/complaints";
    }

    @GetMapping("/api/complaints/check-duplicates")
    @ResponseBody
    public List<DuplicateDetectionService.DuplicateCandidate> checkDuplicates(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String building,
            @RequestParam(required = false) String roomNumber,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description) {
        return duplicateDetectionService.findPotentialDuplicates(categoryId, building, roomNumber, title, description);
    }
}
