package com.campusfix;

import com.campusfix.model.*;
import com.campusfix.repository.CategoryRepository;
import com.campusfix.repository.ComplaintRepository;
import com.campusfix.repository.StaffRepository;
import com.campusfix.service.ComplaintService;
import com.campusfix.service.DuplicateDetectionService;
import com.campusfix.service.PriorityService;
import com.campusfix.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CampusFixIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserService userService;
    @Autowired private ComplaintService complaintService;
    @Autowired private PriorityService priorityService;
    @Autowired private DuplicateDetectionService duplicateDetectionService;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private StaffRepository staffRepository;
    @Autowired private ComplaintRepository complaintRepository;

    @Test
    void publicPagesLoadSuccessfully() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"));

        mockMvc.perform(get("/campus-map"))
                .andExpect(status().isOk())
                .andExpect(view().name("campus-map"));

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "aarav@campusfix.edu", roles = {"STUDENT"})
    void roleBasedAccessBlocksStudentFromAdminAndStaff() throws Exception {
        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/staff/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@campusfix.edu", roles = {"ADMIN"})
    void adminDashboardInsightsAndCsvReportWork() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"));

        mockMvc.perform(get("/admin/complaints"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/complaints"));

        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/users"));

        mockMvc.perform(get("/admin/categories"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/categories"));

        mockMvc.perform(get("/admin/reports"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/reports"));

        mockMvc.perform(get("/admin/technical-insights"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/technical-insights"));

        mockMvc.perform(get("/admin/reports/csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv; charset=UTF-8"));
    }

    @Test
    @WithMockUser(username = "karthik.staff@campusfix.edu", roles = {"STAFF"})
    void staffDashboardAndTasksPagesRender() throws Exception {
        mockMvc.perform(get("/staff/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("staff/dashboard"));

        mockMvc.perform(get("/staff/tasks"))
                .andExpect(status().isOk())
                .andExpect(view().name("staff/tasks"));
    }

    @Test
    @WithMockUser(username = "aarav@campusfix.edu", roles = {"STUDENT"})
    void studentPagesAndComplaintDetailRender() throws Exception {
        mockMvc.perform(get("/student/submit"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/submit"));

        mockMvc.perform(get("/student/complaints"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/complaints"));

        Complaint sample = complaintRepository.findByTicketCode("CF-2026-1001").orElseThrow();
        mockMvc.perform(get("/complaints/" + sample.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("complaint-details"));
    }

    @Test
    void smartPriorityAndDuplicateDetectionWork() {
        Category electrical = categoryRepository.findBySlug("electrical-systems").orElseThrow();
        PriorityService.PriorityAssessment assessment = priorityService.assess(
                electrical,
                ComplaintPriority.HIGH,
                "Sparking outlet in Lab 102",
                "Exposed live wire sparking when projector is plugged in."
        );
        assertThat(assessment.priority()).isEqualTo(ComplaintPriority.CRITICAL);
        assertThat(assessment.score()).isGreaterThanOrEqualTo(85);

        Category projector = categoryRepository.findBySlug("classroom-projectors").orElseThrow();
        var duplicates = duplicateDetectionService.findPotentialDuplicates(
                projector.getId(),
                "ISE & CSE Block B",
                "B-204",
                "Projector flickering in room 204",
                "Epson projector shuts off after 5 minutes"
        );
        assertThat(duplicates).isNotEmpty();
        assertThat(duplicates.get(0).similarityPercent()).isGreaterThanOrEqualTo(60);
    }

    @Test
    @WithMockUser(username = "aarav@campusfix.edu", roles = {"STUDENT"})
    void studentSubmitToAdminAssignToStaffResolveLifecycle() throws Exception {
        Category wifi = categoryRepository.findBySlug("wifi-network").orElseThrow();

        mockMvc.perform(post("/student/submit")
                        .with(csrf())
                        .param("categoryId", wifi.getId().toString())
                        .param("title", "Router offline in Seminar Hall 1")
                        .param("description", "No Wi-Fi signal inside Seminar Hall 1 during placement test.")
                        .param("building", "Academic Block A")
                        .param("roomNumber", "A-301")
                        .param("requestedPriority", "HIGH"))
                .andExpect(status().is3xxRedirection());

        Complaint created = complaintRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(c -> c.getTitle().equals("Router offline in Seminar Hall 1"))
                .findFirst()
                .orElseThrow();

        assertThat(created.getStatus()).isEqualTo(ComplaintStatus.SUBMITTED);

        User admin = userService.findByEmail("admin@campusfix.edu");
        Staff staff = staffRepository.findByUserEmailIgnoreCase("karthik.staff@campusfix.edu").orElseThrow();

        complaintService.assignComplaint(created.getId(), staff.getId(), admin, "Check PoE switch.");
        Complaint afterAssign = complaintService.getComplaintById(created.getId());
        assertThat(afterAssign.getStatus()).isEqualTo(ComplaintStatus.ASSIGNED);

        complaintService.updateStatus(created.getId(), ComplaintStatus.IN_PROGRESS, staff.getUser(), "Replacing PoE injector.");
        complaintService.updateStatus(created.getId(), ComplaintStatus.RESOLVED, staff.getUser(), "Wi-Fi restored and speed tested.");

        Complaint resolved = complaintService.getComplaintById(created.getId());
        assertThat(resolved.getStatus()).isEqualTo(ComplaintStatus.RESOLVED);
        assertThat(resolved.getResolvedAt()).isNotNull();
        assertThat(complaintService.getComplaintHistory(created.getId())).hasSize(4);
    }

    @Test
    void studentRegistrationPersistsNewStudent() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Sneha Kulkarni")
                        .param("email", "sneha@campusfix.edu")
                        .param("usn", "1MS24IS099")
                        .param("department", "Information Science & Engineering")
                        .param("semester", "3")
                        .param("phone", "9900112233")
                        .param("password", "Student@123")
                        .param("confirmPassword", "Student@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        Student saved = userService.findStudentByEmail("sneha@campusfix.edu");
        assertThat(saved.getUsn()).isEqualTo("1MS24IS099");
    }
}
