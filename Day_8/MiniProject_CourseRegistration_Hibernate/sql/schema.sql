-- ============================================================================
-- Online Student Course Registration & Management System
-- Database Schema & Seed Data (MySQL 8.0+)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS course_registration_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE course_registration_db;

-- Drop in reverse dependency order for clean re-initialization
DROP TABLE IF EXISTS password_reset_tokens;
DROP TABLE IF EXISTS registrations;
DROP TABLE IF EXISTS courses;
DROP TABLE IF EXISTS students;

-- 1. Students & Administrators Table
CREATE TABLE students (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    email      VARCHAR(100) NOT NULL UNIQUE,
    password   VARCHAR(255) NOT NULL,
    mobile     VARCHAR(20)  NOT NULL,
    role       ENUM('STUDENT', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. Courses Table
CREATE TABLE courses (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(150) NOT NULL,
    instructor      VARCHAR(100) NOT NULL,
    duration        VARCHAR(50)  NOT NULL,
    total_seats     INT          NOT NULL,
    available_seats INT          NOT NULL,
    CONSTRAINT chk_total_seats     CHECK (total_seats > 0),
    CONSTRAINT chk_available_seats CHECK (available_seats >= 0 AND available_seats <= total_seats)
) ENGINE=InnoDB;

-- 3. Course Registrations Table
CREATE TABLE registrations (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    student_id        INT       NOT NULL,
    course_id         INT       NOT NULL,
    registration_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reg_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_reg_course  FOREIGN KEY (course_id)  REFERENCES courses(id)  ON DELETE CASCADE,
    CONSTRAINT uq_student_course UNIQUE (student_id, course_id)
) ENGINE=InnoDB;

-- 4. Password Reset Tokens Table (single-use, expiring SHA-256 token hashes)
CREATE TABLE password_reset_tokens (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT       NOT NULL,
    token_hash CHAR(64)  NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    used       BOOLEAN   NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reset_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Helpful indexes for reporting and lookups
CREATE INDEX idx_reg_student   ON registrations(student_id);
CREATE INDEX idx_reg_course    ON registrations(course_id);
CREATE INDEX idx_course_duration ON courses(duration);
CREATE INDEX idx_reset_student ON password_reset_tokens(student_id);
CREATE INDEX idx_reset_expires ON password_reset_tokens(expires_at);

-- ============================================================================
-- Seed Data
-- Demo credentials (salted SHA-256 hashes):
--   Admin   : admin@college.edu  / Admin@123
--   Student : aarav@college.edu  / Student@123
--   Student : priya@college.edu  / Student@123
--   Student : rohan@college.edu  / Student@123
--   Student : meera@college.edu  / Student@123
-- ============================================================================

INSERT INTO students (name, email, password, mobile, role) VALUES
('Dr. Kavita Sharma', 'admin@college.edu',
 'a1b2c3d4e5f60718293a4b5c6d7e8f90:26772a011c894bad86026e5547ed5ca5bc8a4117ae9564b880d11c9cbd47ff57',
 '9876543210', 'ADMIN'),
('Aarav Patel', 'aarav@college.edu',
 '11223344556677889900aabbccddeeff:d02489892bdb54ba2804ab5d6873d8e62c9f41862cbec7ef509ee80a838fdc46',
 '9811223344', 'STUDENT'),
('Priya Nair', 'priya@college.edu',
 '223344556677889900aabbccddeeff11:7fa05d6233bdfffbc6bbf20ee4d43ca893a8599e65bf669415b0761fb34eeafe',
 '9822334455', 'STUDENT'),
('Rohan Deshmukh', 'rohan@college.edu',
 '3344556677889900aabbccddeeff1122:ca0f0cc505d9061b8410d49a1e2243c0f9c422bf7913a9056baf47257e64fe69',
 '9833445566', 'STUDENT'),
('Meera Iyer', 'meera@college.edu',
 '44556677889900aabbccddeeff112233:4f3435a9272afe45f309d2e1ed9896dbf4e52d3a3bfba7caf87318336fdc2221',
 '9844556677', 'STUDENT');

INSERT INTO courses (name, instructor, duration, total_seats, available_seats) VALUES
('Core Java & Data Structures',       'Prof. Rajesh Menon',    '8 Weeks',  30, 27),
('Jakarta Servlets & JSP Web Dev',    'Dr. Sunita Verma',      '6 Weeks',  25, 23),
('Relational Databases & JDBC',       'Prof. Vikram Kulkarni', '6 Weeks',  20, 18),
('Frontend UI with jQuery & AJAX',    'Ms. Ananya Sen',        '4 Weeks',  25, 24),
('Spring Boot Microservices',         'Dr. Arvind Rao',        '12 Weeks', 15, 14),
('Cloud Computing & Docker',          'Prof. Nikhil Joshi',    '8 Weeks',  20, 20),
('Machine Learning Foundations',      'Dr. Deepa Krishnan',    '12 Weeks',  2,  0),
('Cybersecurity & Web App Hardening', 'Prof. Siddharth Bose',  '4 Weeks',   3,  1);

-- Seed registrations (counts match total_seats - available_seats above)
INSERT INTO registrations (student_id, course_id) VALUES
(2, 1), (3, 1), (4, 1),       -- 3 enrolled in Core Java (30 -> 27)
(2, 2), (5, 2),               -- 2 enrolled in Jakarta Servlets (25 -> 23)
(3, 3), (4, 3),               -- 2 enrolled in Relational Databases (20 -> 18)
(5, 4),                       -- 1 enrolled in Frontend UI (25 -> 24)
(2, 5),                       -- 1 enrolled in Spring Boot (15 -> 14)
(3, 7), (4, 7),               -- 2 enrolled in Machine Learning (2 -> 0, FULL)
(4, 8), (5, 8);               -- 2 enrolled in Cybersecurity (3 -> 1, LAST SEAT)
