-- ============================================================================
-- CampusFix – Smart Campus Issue Reporting & Maintenance Management System
-- Normalized MySQL Database Schema & Realistic Sample Data
-- Database: campusfix_db
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `campusfix_db`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `campusfix_db`;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `notifications`;
DROP TABLE IF EXISTS `complaint_history`;
DROP TABLE IF EXISTS `assignments`;
DROP TABLE IF EXISTS `complaints`;
DROP TABLE IF EXISTS `categories`;
DROP TABLE IF EXISTS `staff`;
DROP TABLE IF EXISTS `students`;
DROP TABLE IF EXISTS `users`;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. Users Table (Authentication & Role-Based Access)
CREATE TABLE `users` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `full_name` VARCHAR(120) NOT NULL,
  `email` VARCHAR(160) NOT NULL,
  `password_hash` VARCHAR(255) NOT NULL,
  `role` ENUM('STUDENT', 'STAFF', 'ADMIN') NOT NULL,
  `active` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_users_email` (`email`),
  KEY `idx_users_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Students Profile Table
CREATE TABLE `students` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `usn` VARCHAR(40) NOT NULL,
  `department` VARCHAR(100) NOT NULL,
  `semester` INT NOT NULL DEFAULT 1,
  `phone` VARCHAR(25) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_students_user` (`user_id`),
  UNIQUE KEY `uq_students_usn` (`usn`),
  CONSTRAINT `fk_students_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Maintenance Staff Profile Table
CREATE TABLE `staff` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `employee_code` VARCHAR(40) NOT NULL,
  `specialization` VARCHAR(120) NOT NULL,
  `department` VARCHAR(100) NOT NULL,
  `phone` VARCHAR(25) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_staff_user` (`user_id`),
  UNIQUE KEY `uq_staff_emp_code` (`employee_code`),
  CONSTRAINT `fk_staff_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Complaint Categories Table
CREATE TABLE `categories` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(100) NOT NULL,
  `slug` VARCHAR(100) NOT NULL,
  `default_severity_weight` INT NOT NULL DEFAULT 2,
  `description` VARCHAR(255) DEFAULT NULL,
  `active` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_categories_name` (`name`),
  UNIQUE KEY `uq_categories_slug` (`slug`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Complaints Table
CREATE TABLE `complaints` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `ticket_code` VARCHAR(32) NOT NULL,
  `student_id` BIGINT NOT NULL,
  `category_id` BIGINT NOT NULL,
  `title` VARCHAR(180) NOT NULL,
  `description` TEXT NOT NULL,
  `building` VARCHAR(100) NOT NULL,
  `room_number` VARCHAR(40) NOT NULL,
  `priority` ENUM('LOW', 'MEDIUM', 'HIGH', 'CRITICAL') NOT NULL DEFAULT 'MEDIUM',
  `priority_score` INT NOT NULL DEFAULT 50,
  `status` ENUM('SUBMITTED', 'UNDER_REVIEW', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'REJECTED') NOT NULL DEFAULT 'SUBMITTED',
  `image_path` VARCHAR(255) DEFAULT NULL,
  `resolution_notes` TEXT DEFAULT NULL,
  `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  `resolved_at` DATETIME(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_complaints_ticket` (`ticket_code`),
  KEY `idx_complaints_student` (`student_id`),
  KEY `idx_complaints_category` (`category_id`),
  KEY `idx_complaints_status` (`status`),
  KEY `idx_complaints_priority` (`priority`),
  KEY `idx_complaints_building` (`building`),
  CONSTRAINT `fk_complaints_student` FOREIGN KEY (`student_id`) REFERENCES `students` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_complaints_category` FOREIGN KEY (`category_id`) REFERENCES `categories` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Assignments Table
CREATE TABLE `assignments` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `complaint_id` BIGINT NOT NULL,
  `staff_id` BIGINT NOT NULL,
  `assigned_by_user_id` BIGINT NOT NULL,
  `assigned_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `notes` VARCHAR(500) DEFAULT NULL,
  `active` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  KEY `idx_assign_complaint` (`complaint_id`),
  KEY `idx_assign_staff` (`staff_id`),
  CONSTRAINT `fk_assign_complaint` FOREIGN KEY (`complaint_id`) REFERENCES `complaints` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_assign_staff` FOREIGN KEY (`staff_id`) REFERENCES `staff` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_assign_by` FOREIGN KEY (`assigned_by_user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Complaint History (Audit Trail)
CREATE TABLE `complaint_history` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `complaint_id` BIGINT NOT NULL,
  `old_status` ENUM('SUBMITTED', 'UNDER_REVIEW', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'REJECTED') DEFAULT NULL,
  `new_status` ENUM('SUBMITTED', 'UNDER_REVIEW', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'REJECTED') NOT NULL,
  `changed_by_user_id` BIGINT NOT NULL,
  `remarks` VARCHAR(500) NOT NULL,
  `changed_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`id`),
  KEY `idx_history_complaint` (`complaint_id`),
  CONSTRAINT `fk_history_complaint` FOREIGN KEY (`complaint_id`) REFERENCES `complaints` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_history_user` FOREIGN KEY (`changed_by_user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Notifications Table
CREATE TABLE `notifications` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `complaint_id` BIGINT DEFAULT NULL,
  `title` VARCHAR(150) NOT NULL,
  `message` VARCHAR(500) NOT NULL,
  `is_read` TINYINT(1) NOT NULL DEFAULT 0,
  `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`id`),
  KEY `idx_notif_user_read` (`user_id`, `is_read`),
  CONSTRAINT `fk_notif_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_notif_complaint` FOREIGN KEY (`complaint_id`) REFERENCES `complaints` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- Sample Seed Data (Passwords: Admin@123, Staff@123, Student@123)
-- DataSeeder.java also seeds these automatically if the users table is empty.
-- ============================================================================

INSERT INTO `users` (`id`, `full_name`, `email`, `password_hash`, `role`, `active`) VALUES
(1, 'Campus Administrator', 'admin@campusfix.edu', '$2a$10$2EnL//xuG/GLb94sKNPwsehJt1eMNbNv.2JcfHjTVapIi2ceup7he', 'ADMIN', 1),
(2, 'Karthik Rao', 'karthik.staff@campusfix.edu', '$2a$10$tpj0V5XMYsk7W38txMMoP.mjOqv07W.hlOQ3WGS4YAp3wTad2eMzO', 'STAFF', 1),
(3, 'Meena Kumari', 'meena.staff@campusfix.edu', '$2a$10$tpj0V5XMYsk7W38txMMoP.mjOqv07W.hlOQ3WGS4YAp3wTad2eMzO', 'STAFF', 1),
(4, 'Suresh Babu', 'suresh.staff@campusfix.edu', '$2a$10$tpj0V5XMYsk7W38txMMoP.mjOqv07W.hlOQ3WGS4YAp3wTad2eMzO', 'STAFF', 1),
(5, 'Aarav Sharma', 'aarav@campusfix.edu', '$2a$10$oaEELIoCBWddMQ4DOmMHh.GF4Z1rjl5D/MXik.1LI90jKCe4tKYde', 'STUDENT', 1),
(6, 'Priya Nair', 'priya@campusfix.edu', '$2a$10$oaEELIoCBWddMQ4DOmMHh.GF4Z1rjl5D/MXik.1LI90jKCe4tKYde', 'STUDENT', 1),
(7, 'Rohan Verma', 'rohan@campusfix.edu', '$2a$10$oaEELIoCBWddMQ4DOmMHh.GF4Z1rjl5D/MXik.1LI90jKCe4tKYde', 'STUDENT', 1);

INSERT INTO `staff` (`id`, `user_id`, `employee_code`, `specialization`, `department`, `phone`) VALUES
(1, 2, 'STF-101', 'IT & AV Systems', 'Campus IT Cell', '9845011101'),
(2, 3, 'STF-102', 'Electrical & Lab Equipment', 'Electrical Maintenance', '9845011102'),
(3, 4, 'STF-103', 'Plumbing & Civil Works', 'Facilities & Estates', '9845011103');

INSERT INTO `students` (`id`, `user_id`, `usn`, `department`, `semester`, `phone`) VALUES
(1, 5, '1MS23IS014', 'Information Science & Engineering', 4, '9880012301'),
(2, 6, '1MS23CS042', 'Computer Science & Engineering', 4, '9880012302'),
(3, 7, '1MS22EC089', 'Electronics & Communication', 6, '9880012303');

INSERT INTO `categories` (`id`, `name`, `slug`, `default_severity_weight`, `description`, `active`) VALUES
(1, 'Classroom Projectors', 'classroom-projectors', 3, 'AV projectors, HDMI cables, smart boards', 1),
(2, 'Benches & Furniture', 'benches-furniture', 2, 'Damaged desks, benches, podiums, chairs', 1),
(3, 'Laboratory Equipment', 'laboratory-equipment', 3, 'Lab workstations, oscilloscopes, apparatus', 1),
(4, 'Wi-Fi & Network', 'wifi-network', 3, 'Campus Wi-Fi dropouts, LAN ports, routers', 1),
(5, 'Water Leakage', 'water-leakage', 4, 'Pipe leaks, ceiling seepage, drinking water coolers', 1),
(6, 'Electrical Systems', 'electrical-systems', 4, 'Switches, ceiling fans, lights, socket sparking', 1),
(7, 'Washroom Maintenance', 'washroom-maintenance', 3, 'Sanitation, taps, flush systems, ventilation', 1),
(8, 'Library Facilities', 'library-facilities', 2, 'Reading room lighting, AC, study carrels', 1);

INSERT INTO `complaints` (`id`, `ticket_code`, `student_id`, `category_id`, `title`, `description`, `building`, `room_number`, `priority`, `priority_score`, `status`, `image_path`, `resolution_notes`, `created_at`, `resolved_at`) VALUES
(1, 'CF-2026-1001', 1, 1, 'Projector lamp flickering in Room 204', 'The ceiling-mounted Epson projector flickers and shuts off after 5 minutes during ISE lectures.', 'ISE & CSE Block B', 'B-204', 'HIGH', 78, 'IN_PROGRESS', '/images/samples/projector.svg', NULL, DATE_SUB(NOW(), INTERVAL 2 DAY), NULL),
(2, 'CF-2026-1002', 2, 5, 'Water leakage near second floor drinking cooler', 'Continuous water leakage from the inlet pipe creating a slippery floor outside Lab 301.', 'Science & Labs Block C', 'C-301', 'CRITICAL', 94, 'ASSIGNED', '/images/samples/plumbing.svg', NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), NULL),
(3, 'CF-2026-1003', 3, 4, 'Zero Wi-Fi connectivity in Central Library Reading Hall', 'Students unable to obtain IP address from CampusNet-5G access point on the east wing.', 'Central Library', 'LIB-2F', 'HIGH', 74, 'UNDER_REVIEW', '/images/samples/wifi.svg', NULL, DATE_SUB(NOW(), INTERVAL 18 HOUR), NULL),
(4, 'CF-2026-1004', 1, 6, 'Sparking power socket in Electronics Lab Bench 4', 'Power outlet sparks when oscilloscope plug is inserted. Needs immediate breaker check.', 'Science & Labs Block C', 'C-105', 'CRITICAL', 96, 'RESOLVED', '/images/samples/electrical.svg', 'Replaced faulty 16A modular socket and tested earth leakage circuit breaker.', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 70 HOUR)),
(5, 'CF-2026-1005', 2, 2, 'Two broken wooden benches in Lecture Hall 102', 'Backrest bolts snapped on front-row benches; sharp metal edge exposed.', 'Academic Block A', 'A-102', 'MEDIUM', 52, 'SUBMITTED', '/images/samples/furniture.svg', NULL, DATE_SUB(NOW(), INTERVAL 6 HOUR), NULL),
(6, 'CF-2026-1006', 3, 7, 'Washroom tap leaking continuously on ground floor', 'Push tap in mens washroom does not shut off after use.', 'Hostel & Washroom Wing', 'HW-G02', 'MEDIUM', 58, 'RESOLVED', '/images/samples/plumbing.svg', 'Installed new brass cartridge valve and checked water pressure.', DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 92 HOUR));

INSERT INTO `assignments` (`id`, `complaint_id`, `staff_id`, `assigned_by_user_id`, `notes`, `active`) VALUES
(1, 1, 1, 1, 'Inspect HDMI splitter and lamp hours.', 1),
(2, 2, 3, 1, 'Urgent pipe seal inspection required.', 1),
(3, 4, 2, 1, 'Completed electrical safety replacement.', 0),
(4, 6, 3, 1, 'Plumbing fixture replaced.', 0);

INSERT INTO `complaint_history` (`complaint_id`, `old_status`, `new_status`, `changed_by_user_id`, `remarks`) VALUES
(1, NULL, 'SUBMITTED', 5, 'Complaint submitted by student.'),
(1, 'SUBMITTED', 'ASSIGNED', 1, 'Assigned to Karthik Rao (IT & AV Systems).'),
(1, 'ASSIGNED', 'IN_PROGRESS', 2, 'Ordered replacement lamp module; testing VGA/HDMI port.'),
(2, NULL, 'SUBMITTED', 6, 'Complaint submitted by student.'),
(2, 'SUBMITTED', 'ASSIGNED', 1, 'Escalated to Suresh Babu for urgent plumbing repair.'),
(3, NULL, 'SUBMITTED', 7, 'Complaint submitted by student.'),
(3, 'SUBMITTED', 'UNDER_REVIEW', 1, 'Network team checking access point logs.'),
(4, NULL, 'SUBMITTED', 5, 'Urgent electrical issue reported.'),
(4, 'SUBMITTED', 'ASSIGNED', 1, 'Assigned to Meena Kumari.'),
(4, 'ASSIGNED', 'RESOLVED', 3, 'Replaced faulty 16A socket and verified earthing.'),
(5, NULL, 'SUBMITTED', 6, 'Complaint submitted by student.'),
(6, NULL, 'SUBMITTED', 7, 'Complaint submitted by student.'),
(6, 'SUBMITTED', 'RESOLVED', 4, 'Tap cartridge replaced.');

INSERT INTO `notifications` (`user_id`, `complaint_id`, `title`, `message`, `is_read`) VALUES
(5, 1, 'Work In Progress', 'Ticket CF-2026-1001 is now In Progress with Karthik Rao.', 0),
(5, 4, 'Complaint Resolved', 'Ticket CF-2026-1004 has been marked Resolved.', 1),
(6, 2, 'Technician Assigned', 'Ticket CF-2026-1002 has been assigned to Suresh Babu.', 0),
(2, 1, 'Assigned Task', 'You have an active task: CF-2026-1001 in ISE & CSE Block B.', 0),
(4, 2, 'Critical Assignment', 'Urgent leak reported in Science & Labs Block C (C-301).', 0);
