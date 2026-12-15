package com.campusfix.service;

import com.campusfix.model.Role;
import com.campusfix.model.Staff;
import com.campusfix.model.Student;
import com.campusfix.model.User;
import com.campusfix.repository.StaffRepository;
import com.campusfix.repository.StudentRepository;
import com.campusfix.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final StaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       StudentRepository studentRepository,
                       StaffRepository staffRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.staffRepository = staffRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User findByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + email));
    }

    public Student findStudentByEmail(String email) {
        return studentRepository.findByUserEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("Student profile not found for: " + email));
    }

    public Staff findStaffByEmail(String email) {
        return staffRepository.findByUserEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("Staff profile not found for: " + email));
    }

    @Transactional
    public Student registerStudent(String fullName, String email, String usn, String department,
                                   int semester, String phone, String password, String confirmPassword) {
        String cleanEmail = email.trim().toLowerCase();
        String cleanUsn = usn.trim().toUpperCase();

        if (fullName == null || fullName.trim().length() < 2) {
            throw new IllegalArgumentException("Full name must be at least 2 characters.");
        }
        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        if (studentRepository.existsByUsnIgnoreCase(cleanUsn)) {
            throw new IllegalArgumentException("This Student USN / ID is already registered.");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters long.");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Password and Confirm Password do not match.");
        }

        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(cleanEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(Role.STUDENT);
        user.setActive(true);
        user = userRepository.save(user);

        Student student = new Student();
        student.setUser(user);
        student.setUsn(cleanUsn);
        student.setDepartment(department.trim());
        student.setSemester(Math.max(1, Math.min(8, semester)));
        student.setPhone(phone != null ? phone.trim() : null);
        return studentRepository.save(student);
    }

    @Transactional
    public Staff createStaffMember(String fullName, String email, String employeeCode,
                                   String specialization, String department, String phone, String password) {
        String cleanEmail = email.trim().toLowerCase();
        String cleanCode = employeeCode.trim().toUpperCase();

        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new IllegalArgumentException("Email already exists.");
        }
        if (staffRepository.existsByEmployeeCodeIgnoreCase(cleanCode)) {
            throw new IllegalArgumentException("Employee code already exists.");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        }

        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(cleanEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(Role.STAFF);
        user.setActive(true);
        user = userRepository.save(user);

        Staff staff = new Staff();
        staff.setUser(user);
        staff.setEmployeeCode(cleanCode);
        staff.setSpecialization(specialization.trim());
        staff.setDepartment(department.trim());
        staff.setPhone(phone != null ? phone.trim() : null);
        return staffRepository.save(staff);
    }

    @Transactional
    public void toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        if (user.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException("Cannot suspend administrator account.");
        }
        user.setActive(!user.isActive());
        userRepository.save(user);
    }

    public List<Student> getAllStudents() {
        return studentRepository.findAllByOrderByIdDesc();
    }

    public List<Staff> getAllStaff() {
        return staffRepository.findAll();
    }

    public List<Staff> getActiveStaff() {
        return staffRepository.findByUserActiveTrueOrderByUserFullNameAsc();
    }
}
