package com.campusfix.config;

import com.campusfix.model.*;
import com.campusfix.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final StaffRepository staffRepository;
    private final CategoryRepository categoryRepository;
    private final ComplaintRepository complaintRepository;
    private final AssignmentRepository assignmentRepository;
    private final ComplaintHistoryRepository historyRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository,
                      StudentRepository studentRepository,
                      StaffRepository staffRepository,
                      CategoryRepository categoryRepository,
                      ComplaintRepository complaintRepository,
                      AssignmentRepository assignmentRepository,
                      ComplaintHistoryRepository historyRepository,
                      NotificationRepository notificationRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.staffRepository = staffRepository;
        this.categoryRepository = categoryRepository;
        this.complaintRepository = complaintRepository;
        this.assignmentRepository = assignmentRepository;
        this.historyRepository = historyRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        // 1. Seed Users
        User admin = createUser("Campus Administrator", "admin@campusfix.edu", "Admin@123", Role.ADMIN);

        User staffUser1 = createUser("Karthik Rao", "karthik.staff@campusfix.edu", "Staff@123", Role.STAFF);
        User staffUser2 = createUser("Meena Kumari", "meena.staff@campusfix.edu", "Staff@123", Role.STAFF);
        User staffUser3 = createUser("Suresh Babu", "suresh.staff@campusfix.edu", "Staff@123", Role.STAFF);

        User stuUser1 = createUser("Aarav Sharma", "aarav@campusfix.edu", "Student@123", Role.STUDENT);
        User stuUser2 = createUser("Priya Nair", "priya@campusfix.edu", "Student@123", Role.STUDENT);
        User stuUser3 = createUser("Rohan Verma", "rohan@campusfix.edu", "Student@123", Role.STUDENT);

        // 2. Seed Staff Profiles
        Staff staff1 = createStaff(staffUser1, "STF-101", "IT & AV Systems", "Campus IT Cell", "9845011101");
        Staff staff2 = createStaff(staffUser2, "STF-102", "Electrical & Lab Equipment", "Electrical Maintenance", "9845011102");
        Staff staff3 = createStaff(staffUser3, "STF-103", "Plumbing & Civil Works", "Facilities & Estates", "9845011103");

        // 3. Seed Student Profiles
        Student stu1 = createStudent(stuUser1, "1MS23IS014", "Information Science & Engineering", 4, "9880012301");
        Student stu2 = createStudent(stuUser2, "1MS23CS042", "Computer Science & Engineering", 4, "9880012302");
        Student stu3 = createStudent(stuUser3, "1MS22EC089", "Electronics & Communication", 6, "9880012303");

        // 4. Seed Categories
        Category catProjector = createCategory("Classroom Projectors", "classroom-projectors", 3, "AV projectors, HDMI cables, smart boards");
        Category catFurniture = createCategory("Benches & Furniture", "benches-furniture", 2, "Damaged desks, benches, podiums, chairs");
        Category catLab = createCategory("Laboratory Equipment", "laboratory-equipment", 3, "Lab workstations, oscilloscopes, apparatus");
        Category catWifi = createCategory("Wi-Fi & Network", "wifi-network", 3, "Campus Wi-Fi dropouts, LAN ports, routers");
        Category catWater = createCategory("Water Leakage", "water-leakage", 4, "Pipe leaks, ceiling seepage, drinking water coolers");
        Category catElectrical = createCategory("Electrical Systems", "electrical-systems", 4, "Switches, ceiling fans, lights, socket sparking");
        Category catWashroom = createCategory("Washroom Maintenance", "washroom-maintenance", 3, "Sanitation, taps, flush systems, ventilation");
        Category catLibrary = createCategory("Library Facilities", "library-facilities", 2, "Reading room lighting, AC, study carrels");

        // 5. Seed Sample Complaints
        Complaint c1 = createComplaint("CF-2026-1001", stu1, catProjector,
                "Projector lamp flickering in Room 204",
                "The ceiling-mounted Epson projector flickers and shuts off after 5 minutes during ISE lectures.",
                "ISE & CSE Block B", "B-204", ComplaintPriority.HIGH, 78, ComplaintStatus.IN_PROGRESS,
                "/images/samples/projector.svg", null, LocalDateTime.now().minusDays(2), null);

        Complaint c2 = createComplaint("CF-2026-1002", stu2, catWater,
                "Water leakage near second floor drinking cooler",
                "Continuous water leakage from the inlet pipe creating a slippery floor outside Lab 301.",
                "Science & Labs Block C", "C-301", ComplaintPriority.CRITICAL, 94, ComplaintStatus.ASSIGNED,
                "/images/samples/plumbing.svg", null, LocalDateTime.now().minusDays(1), null);

        Complaint c3 = createComplaint("CF-2026-1003", stu3, catWifi,
                "Zero Wi-Fi connectivity in Central Library Reading Hall",
                "Students unable to obtain IP address from CampusNet-5G access point on the east wing.",
                "Central Library", "LIB-2F", ComplaintPriority.HIGH, 74, ComplaintStatus.UNDER_REVIEW,
                "/images/samples/wifi.svg", null, LocalDateTime.now().minusHours(18), null);

        Complaint c4 = createComplaint("CF-2026-1004", stu1, catElectrical,
                "Sparking power socket in Electronics Lab Bench 4",
                "Power outlet sparks when oscilloscope plug is inserted. Needs immediate breaker check.",
                "Science & Labs Block C", "C-105", ComplaintPriority.CRITICAL, 96, ComplaintStatus.RESOLVED,
                "/images/samples/electrical.svg",
                "Replaced faulty 16A modular socket and tested earth leakage circuit breaker.",
                LocalDateTime.now().minusDays(4), LocalDateTime.now().minusDays(3).plusHours(6));

        Complaint c5 = createComplaint("CF-2026-1005", stu2, catFurniture,
                "Two broken wooden benches in Lecture Hall 102",
                "Backrest bolts snapped on front-row benches; sharp metal edge exposed.",
                "Academic Block A", "A-102", ComplaintPriority.MEDIUM, 52, ComplaintStatus.SUBMITTED,
                "/images/samples/furniture.svg", null, LocalDateTime.now().minusHours(6), null);

        Complaint c6 = createComplaint("CF-2026-1006", stu3, catWashroom,
                "Washroom tap leaking continuously on ground floor",
                "Push tap in men's washroom does not shut off after use.",
                "Hostel & Washroom Wing", "HW-G02", ComplaintPriority.MEDIUM, 58, ComplaintStatus.RESOLVED,
                "/images/samples/plumbing.svg",
                "Installed new brass cartridge valve and checked water pressure.",
                LocalDateTime.now().minusDays(5), LocalDateTime.now().minusDays(4).plusHours(4));

        // 6. Assignments & Audit Histories
        assignComplaint(c1, staff1, admin, "Inspect HDMI splitter and lamp hours.");
        assignComplaint(c2, staff3, admin, "Urgent pipe seal inspection required.");
        assignComplaint(c4, staff2, admin, "Completed electrical safety replacement.");
        assignComplaint(c6, staff3, admin, "Plumbing fixture replaced.");

        addHistory(c1, null, ComplaintStatus.SUBMITTED, stuUser1, "Complaint submitted by student.");
        addHistory(c1, ComplaintStatus.SUBMITTED, ComplaintStatus.ASSIGNED, admin, "Assigned to Karthik Rao (IT & AV Systems).");
        addHistory(c1, ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS, staffUser1, "Ordered replacement lamp module; testing VGA/HDMI port.");

        addHistory(c2, null, ComplaintStatus.SUBMITTED, stuUser2, "Complaint submitted by student.");
        addHistory(c2, ComplaintStatus.SUBMITTED, ComplaintStatus.ASSIGNED, admin, "Escalated to Suresh Babu for urgent plumbing repair.");

        addHistory(c3, null, ComplaintStatus.SUBMITTED, stuUser3, "Complaint submitted by student.");
        addHistory(c3, ComplaintStatus.SUBMITTED, ComplaintStatus.UNDER_REVIEW, admin, "Network team checking access point logs.");

        addHistory(c4, null, ComplaintStatus.SUBMITTED, stuUser1, "Urgent electrical issue reported.");
        addHistory(c4, ComplaintStatus.SUBMITTED, ComplaintStatus.ASSIGNED, admin, "Assigned to Meena Kumari.");
        addHistory(c4, ComplaintStatus.ASSIGNED, ComplaintStatus.RESOLVED, staffUser2, "Replaced faulty 16A socket and verified earthing.");

        addHistory(c5, null, ComplaintStatus.SUBMITTED, stuUser2, "Complaint submitted by student.");

        addHistory(c6, null, ComplaintStatus.SUBMITTED, stuUser3, "Complaint submitted by student.");
        addHistory(c6, ComplaintStatus.SUBMITTED, ComplaintStatus.RESOLVED, staffUser3, "Tap cartridge replaced.");

        // 7. Notifications
        createNotification(stuUser1, c1, "Work In Progress", "Ticket CF-2026-1001 is now In Progress with Karthik Rao.", false);
        createNotification(stuUser1, c4, "Complaint Resolved", "Ticket CF-2026-1004 has been marked Resolved.", true);
        createNotification(stuUser2, c2, "Technician Assigned", "Ticket CF-2026-1002 has been assigned to Suresh Babu.", false);
        createNotification(staffUser1, c1, "Assigned Task", "You have an active task: CF-2026-1001 in ISE & CSE Block B.", false);
        createNotification(staffUser3, c2, "Critical Assignment", "Urgent leak reported in Science & Labs Block C (C-301).", false);
    }

    private User createUser(String name, String email, String rawPassword, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setActive(true);
        return userRepository.save(u);
    }

    private Student createStudent(User u, String usn, String dept, int sem, String phone) {
        Student s = new Student();
        s.setUser(u);
        s.setUsn(usn);
        s.setDepartment(dept);
        s.setSemester(sem);
        s.setPhone(phone);
        return studentRepository.save(s);
    }

    private Staff createStaff(User u, String code, String spec, String dept, String phone) {
        Staff s = new Staff();
        s.setUser(u);
        s.setEmployeeCode(code);
        s.setSpecialization(spec);
        s.setDepartment(dept);
        s.setPhone(phone);
        return staffRepository.save(s);
    }

    private Category createCategory(String name, String slug, int weight, String desc) {
        Category c = new Category();
        c.setName(name);
        c.setSlug(slug);
        c.setDefaultSeverityWeight(weight);
        c.setDescription(desc);
        c.setActive(true);
        return categoryRepository.save(c);
    }

    private Complaint createComplaint(String ticket, Student stu, Category cat, String title, String desc,
                                      String building, String room, ComplaintPriority prio, int score,
                                      ComplaintStatus status, String imagePath, String resNotes,
                                      LocalDateTime createdAt, LocalDateTime resolvedAt) {
        Complaint c = new Complaint();
        c.setTicketCode(ticket);
        c.setStudent(stu);
        c.setCategory(cat);
        c.setTitle(title);
        c.setDescription(desc);
        c.setBuilding(building);
        c.setRoomNumber(room);
        c.setPriority(prio);
        c.setPriorityScore(score);
        c.setStatus(status);
        c.setImagePath(imagePath);
        c.setResolutionNotes(resNotes);
        c.setCreatedAt(createdAt);
        c.setResolvedAt(resolvedAt);
        return complaintRepository.save(c);
    }

    private void assignComplaint(Complaint c, Staff staff, User admin, String notes) {
        Assignment a = new Assignment();
        a.setComplaint(c);
        a.setStaff(staff);
        a.setAssignedBy(admin);
        a.setNotes(notes);
        a.setActive(c.getStatus() != ComplaintStatus.RESOLVED && c.getStatus() != ComplaintStatus.REJECTED);
        assignmentRepository.save(a);
    }

    private void addHistory(Complaint c, ComplaintStatus oldS, ComplaintStatus newS, User by, String remarks) {
        ComplaintHistory h = new ComplaintHistory();
        h.setComplaint(c);
        h.setOldStatus(oldS);
        h.setNewStatus(newS);
        h.setChangedBy(by);
        h.setRemarks(remarks);
        historyRepository.save(h);
    }

    private void createNotification(User user, Complaint c, String title, String msg, boolean read) {
        Notification n = new Notification();
        n.setUser(user);
        n.setComplaint(c);
        n.setTitle(title);
        n.setMessage(msg);
        n.setRead(read);
        notificationRepository.save(n);
    }
}
