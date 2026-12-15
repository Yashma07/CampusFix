package com.campusfix.controller;

import com.campusfix.model.Assignment;
import com.campusfix.model.ComplaintStatus;
import com.campusfix.model.Staff;
import com.campusfix.service.ComplaintService;
import com.campusfix.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/staff")
public class StaffController {

    private final UserService userService;
    private final ComplaintService complaintService;

    public StaffController(UserService userService, ComplaintService complaintService) {
        this.userService = userService;
        this.complaintService = complaintService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication auth, Model model) {
        Staff staff = userService.findStaffByEmail(auth.getName());
        List<Assignment> allTasks = complaintService.getAllAssignmentsForStaff(staff.getId());
        List<Assignment> activeTasks = allTasks.stream().filter(Assignment::isActive).toList();

        long inProgress = activeTasks.stream()
                .filter(a -> a.getComplaint().getStatus() == ComplaintStatus.IN_PROGRESS)
                .count();
        long completed = allTasks.stream()
                .filter(a -> a.getComplaint().getStatus() == ComplaintStatus.RESOLVED)
                .count();
        long pending = activeTasks.size() - inProgress;

        model.addAttribute("staff", staff);
        model.addAttribute("activeTasks", activeTasks);
        model.addAttribute("pendingCount", pending);
        model.addAttribute("inProgressCount", inProgress);
        model.addAttribute("completedCount", completed);
        model.addAttribute("notifications", complaintService.getNotificationsForUser(staff.getUser().getId()));
        model.addAttribute("unreadCount", complaintService.getUnreadNotificationCount(staff.getUser().getId()));
        return "staff/dashboard";
    }

    @GetMapping("/tasks")
    public String tasks(Authentication auth,
                        @RequestParam(defaultValue = "active") String view,
                        Model model) {
        Staff staff = userService.findStaffByEmail(auth.getName());
        List<Assignment> tasks;

        if ("completed".equalsIgnoreCase(view)) {
            tasks = complaintService.getAllAssignmentsForStaff(staff.getId()).stream()
                    .filter(a -> a.getComplaint().getStatus() == ComplaintStatus.RESOLVED
                            || a.getComplaint().getStatus() == ComplaintStatus.REJECTED)
                    .toList();
        } else if ("in_progress".equalsIgnoreCase(view)) {
            tasks = complaintService.getAssignmentsForStaff(staff.getId()).stream()
                    .filter(a -> a.getComplaint().getStatus() == ComplaintStatus.IN_PROGRESS)
                    .toList();
        } else {
            tasks = complaintService.getAssignmentsForStaff(staff.getId());
        }

        model.addAttribute("staff", staff);
        model.addAttribute("tasks", tasks);
        model.addAttribute("view", view);
        return "staff/tasks";
    }

    @PostMapping("/tasks/{complaintId}/status")
    public String updateTaskStatus(Authentication auth,
                                   @PathVariable Long complaintId,
                                   @RequestParam ComplaintStatus newStatus,
                                   @RequestParam(required = false) String resolutionNotes,
                                   RedirectAttributes redirectAttributes) {
        Staff staff = userService.findStaffByEmail(auth.getName());
        Assignment activeAssignment = complaintService.getActiveAssignment(complaintId)
                .orElseThrow(() -> new IllegalArgumentException("This complaint does not have an active assignment."));

        if (!activeAssignment.getStaff().getId().equals(staff.getId())) {
            throw new IllegalArgumentException("You can only update complaints assigned to you.");
        }

        try {
            complaintService.updateStatus(complaintId, newStatus, staff.getUser(), resolutionNotes);
            redirectAttributes.addFlashAttribute("successMsg", "Task status updated to " + newStatus.getDisplayName() + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/staff/tasks";
    }
}
