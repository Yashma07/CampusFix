package com.campusfix.controller;

import com.campusfix.model.*;
import com.campusfix.repository.CategoryRepository;
import com.campusfix.repository.ComplaintRepository;
import com.campusfix.service.*;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AnalyticsService analyticsService;
    private final ComplaintService complaintService;
    private final UserService userService;
    private final TechnicalInsightsService technicalInsightsService;
    private final CategoryRepository categoryRepository;
    private final ComplaintRepository complaintRepository;

    public AdminController(AnalyticsService analyticsService,
                           ComplaintService complaintService,
                           UserService userService,
                           TechnicalInsightsService technicalInsightsService,
                           CategoryRepository categoryRepository,
                           ComplaintRepository complaintRepository) {
        this.analyticsService = analyticsService;
        this.complaintService = complaintService;
        this.userService = userService;
        this.technicalInsightsService = technicalInsightsService;
        this.categoryRepository = categoryRepository;
        this.complaintRepository = complaintRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("metrics", analyticsService.getDashboardMetrics());
        model.addAttribute("recentComplaints", complaintRepository.findTop8ByOrderByCreatedAtDesc());
        model.addAttribute("mapBuildings", analyticsService.getCampusMapSummary());
        return "admin/dashboard";
    }

    @GetMapping("/complaints")
    public String complaints(@RequestParam(required = false) String q,
                             @RequestParam(required = false) Long categoryId,
                             @RequestParam(required = false) String building,
                             @RequestParam(required = false) ComplaintStatus status,
                             @RequestParam(required = false) ComplaintPriority priority,
                             @RequestParam(defaultValue = "newest") String sort,
                             Model model) {
        List<Complaint> list = complaintService.filterAndSort(q, categoryId, building, status, priority, sort);
        model.addAttribute("complaints", list);
        model.addAttribute("categories", categoryRepository.findAllByOrderByNameAsc());
        model.addAttribute("buildings", ComplaintService.CAMPUS_BUILDINGS);
        model.addAttribute("statuses", ComplaintStatus.values());
        model.addAttribute("priorities", ComplaintPriority.values());
        model.addAttribute("staffList", userService.getActiveStaff());
        model.addAttribute("q", q);
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("selectedBuilding", building);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedPriority", priority);
        model.addAttribute("selectedSort", sort);
        return "admin/complaints";
    }

    @PostMapping("/complaints/{id}/assign")
    public String assignComplaint(@PathVariable Long id,
                                  @RequestParam Long staffId,
                                  @RequestParam(required = false) String notes,
                                  Authentication auth,
                                  RedirectAttributes redirectAttributes) {
        User admin = userService.findByEmail(auth.getName());
        try {
            complaintService.assignComplaint(id, staffId, admin, notes);
            redirectAttributes.addFlashAttribute("successMsg", "Complaint assigned to maintenance staff.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/admin/complaints";
    }

    @PostMapping("/complaints/{id}/priority")
    public String updatePriority(@PathVariable Long id,
                                 @RequestParam ComplaintPriority priority,
                                 Authentication auth,
                                 RedirectAttributes redirectAttributes) {
        User admin = userService.findByEmail(auth.getName());
        complaintService.updatePriority(id, priority, admin);
        redirectAttributes.addFlashAttribute("successMsg", "Complaint priority updated.");
        return "redirect:/admin/complaints";
    }

    @PostMapping("/complaints/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam ComplaintStatus newStatus,
                               @RequestParam(required = false) String resolutionNotes,
                               Authentication auth,
                               RedirectAttributes redirectAttributes) {
        User admin = userService.findByEmail(auth.getName());
        try {
            complaintService.updateStatus(id, newStatus, admin, resolutionNotes);
            redirectAttributes.addFlashAttribute("successMsg", "Status updated to " + newStatus.getDisplayName() + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/admin/complaints";
    }

    @GetMapping("/users")
    public String manageUsers(Model model) {
        model.addAttribute("students", userService.getAllStudents());
        model.addAttribute("staffList", userService.getAllStaff());
        return "admin/users";
    }

    @PostMapping("/users/{userId}/toggle")
    public String toggleUserStatus(@PathVariable Long userId, RedirectAttributes redirectAttributes) {
        try {
            userService.toggleUserStatus(userId);
            redirectAttributes.addFlashAttribute("successMsg", "User account status updated.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/staff/create")
    public String createStaff(@RequestParam String fullName,
                              @RequestParam String email,
                              @RequestParam String employeeCode,
                              @RequestParam String specialization,
                              @RequestParam String department,
                              @RequestParam(required = false) String phone,
                              @RequestParam String password,
                              RedirectAttributes redirectAttributes) {
        try {
            userService.createStaffMember(fullName, email, employeeCode, specialization, department, phone, password);
            redirectAttributes.addFlashAttribute("successMsg", "Maintenance staff member added.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/categories")
    public String manageCategories(Model model) {
        model.addAttribute("categories", categoryRepository.findAllByOrderByNameAsc());
        return "admin/categories";
    }

    @PostMapping("/categories/create")
    public String createCategory(@RequestParam String name,
                                 @RequestParam(defaultValue = "2") int defaultSeverityWeight,
                                 @RequestParam(required = false) String description,
                                 RedirectAttributes redirectAttributes) {
        String cleanName = name.trim();
        if (cleanName.length() < 3) {
            redirectAttributes.addFlashAttribute("errorMsg", "Category name must be at least 3 characters.");
            return "redirect:/admin/categories";
        }
        if (categoryRepository.existsByNameIgnoreCase(cleanName)) {
            redirectAttributes.addFlashAttribute("errorMsg", "Category already exists.");
            return "redirect:/admin/categories";
        }

        Category cat = new Category();
        cat.setName(cleanName);
        cat.setSlug(cleanName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", ""));
        cat.setDefaultSeverityWeight(Math.max(1, Math.min(4, defaultSeverityWeight)));
        cat.setDescription(description != null ? description.trim() : null);
        cat.setActive(true);
        categoryRepository.save(cat);

        redirectAttributes.addFlashAttribute("successMsg", "Category \"" + cleanName + "\" created.");
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/{id}/toggle")
    public String toggleCategory(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Category cat = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found."));
        cat.setActive(!cat.isActive());
        categoryRepository.save(cat);
        redirectAttributes.addFlashAttribute("successMsg", "Category status updated.");
        return "redirect:/admin/categories";
    }

    @GetMapping("/reports")
    public String reports(Model model) {
        model.addAttribute("metrics", analyticsService.getDashboardMetrics());
        model.addAttribute("complaints", complaintRepository.findAllByOrderByCreatedAtDesc());
        return "admin/reports";
    }

    @GetMapping("/reports/csv")
    public void downloadCsv(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"campusfix-complaints-report.csv\"");

        List<Complaint> all = complaintRepository.findAllByOrderByCreatedAtDesc();
        try (PrintWriter writer = response.getWriter()) {
            writer.println("TicketCode,Title,Category,Building,Room,Priority,Score,Status,StudentName,USN,CreatedAt,ResolvedAt");
            for (Complaint c : all) {
                writer.printf("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",%d,\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"%n",
                        csvSafe(c.getTicketCode()),
                        csvSafe(c.getTitle()),
                        csvSafe(c.getCategory().getName()),
                        csvSafe(c.getBuilding()),
                        csvSafe(c.getRoomNumber()),
                        csvSafe(c.getPriority().name()),
                        c.getPriorityScore(),
                        csvSafe(c.getStatus().name()),
                        csvSafe(c.getStudent().getUser().getFullName()),
                        csvSafe(c.getStudent().getUsn()),
                        c.getCreatedAt(),
                        c.getResolvedAt() != null ? c.getResolvedAt() : "");
            }
        }
    }

    @GetMapping("/technical-insights")
    public String technicalInsights(@RequestParam(required = false) String ticket,
                                    @RequestParam(defaultValue = "priorityScore") String sortField,
                                    Model model) {
        model.addAttribute("insights", technicalInsightsService.generateInsights(ticket, sortField));
        model.addAttribute("sortField", sortField);
        return "admin/technical-insights";
    }

    private String csvSafe(String input) {
        if (input == null) return "";
        String cleaned = input.replace("\"", "\"\"");
        if (!cleaned.isEmpty() && "=+-@".indexOf(cleaned.charAt(0)) >= 0) {
            cleaned = "'" + cleaned;
        }
        return cleaned;
    }
}
