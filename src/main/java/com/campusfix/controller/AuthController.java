package com.campusfix.controller;

import com.campusfix.model.User;
import com.campusfix.service.AnalyticsService;
import com.campusfix.service.ComplaintService;
import com.campusfix.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserService userService;
    private final AnalyticsService analyticsService;
    private final ComplaintService complaintService;

    public AuthController(UserService userService,
                          AnalyticsService analyticsService,
                          ComplaintService complaintService) {
        this.userService = userService;
        this.analyticsService = analyticsService;
        this.complaintService = complaintService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("metrics", analyticsService.getDashboardMetrics());
        model.addAttribute("mapBuildings", analyticsService.getCampusMapSummary());
        return "index";
    }

    @GetMapping("/campus-map")
    public String campusMap(Model model) {
        model.addAttribute("mapBuildings", analyticsService.getCampusMapSummary());
        return "campus-map";
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String logout,
                            Model model) {
        if (error != null) {
            model.addAttribute("errorMsg", "Invalid email or password, or account suspended.");
        }
        if (logout != null) {
            model.addAttribute("infoMsg", "You have been logged out securely.");
        }
        return "login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String registerSubmit(@RequestParam String fullName,
                                 @RequestParam String email,
                                 @RequestParam String usn,
                                 @RequestParam String department,
                                 @RequestParam(defaultValue = "1") int semester,
                                 @RequestParam(required = false) String phone,
                                 @RequestParam String password,
                                 @RequestParam String confirmPassword,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        try {
            userService.registerStudent(fullName, email, usn, department, semester, phone, password, confirmPassword);
            redirectAttributes.addFlashAttribute("successMsg", "Student account created! Log in with your college email.");
            return "redirect:/login";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMsg", ex.getMessage());
            model.addAttribute("fullName", fullName);
            model.addAttribute("email", email);
            model.addAttribute("usn", usn);
            model.addAttribute("department", department);
            model.addAttribute("semester", semester);
            model.addAttribute("phone", phone);
            return "register";
        }
    }

    @PostMapping("/notifications/read")
    public String markNotificationsRead(Authentication auth,
                                        @RequestHeader(value = "Referer", required = false) String referer) {
        if (auth != null) {
            User user = userService.findByEmail(auth.getName());
            complaintService.markNotificationsRead(user.getId());
        }
        return "redirect:" + (referer != null && !referer.isBlank() ? referer : "/");
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "access-denied";
    }
}
