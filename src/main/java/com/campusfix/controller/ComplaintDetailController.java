package com.campusfix.controller;

import com.campusfix.model.*;
import com.campusfix.service.ComplaintService;
import com.campusfix.service.UserService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Optional;

@Controller
public class ComplaintDetailController {

    private final ComplaintService complaintService;
    private final UserService userService;

    public ComplaintDetailController(ComplaintService complaintService, UserService userService) {
        this.complaintService = complaintService;
        this.userService = userService;
    }

    @GetMapping("/complaints/{id}")
    public String complaintDetails(@PathVariable Long id, Authentication auth, Model model) {
        User currentUser = userService.findByEmail(auth.getName());
        Complaint complaint = complaintService.getComplaintById(id);
        Optional<Assignment> activeAssignment = complaintService.getActiveAssignment(id);

        if (currentUser.getRole() == Role.STUDENT) {
            if (!complaint.getStudent().getUser().getId().equals(currentUser.getId())) {
                throw new AccessDeniedException("Students can only inspect their own complaints.");
            }
        } else if (currentUser.getRole() == Role.STAFF) {
            boolean assignedToStaff = complaintService.getAssignmentHistory(id).stream()
                    .anyMatch(a -> a.getStaff().getUser().getId().equals(currentUser.getId()));
            if (!assignedToStaff) {
                throw new AccessDeniedException("Staff members can only inspect complaints assigned to them.");
            }
        }

        model.addAttribute("complaint", complaint);
        model.addAttribute("activeAssignment", activeAssignment.orElse(null));
        model.addAttribute("history", complaintService.getComplaintHistory(id));
        model.addAttribute("currentUser", currentUser);
        return "complaint-details";
    }
}
