-- ==========================================
-- 1. AUTHENTICATION DATABASE (Credentials)
-- ==========================================
CREATE DATABASE IF NOT EXISTS auth_db;
USE auth_db;

CREATE TABLE IF NOT EXISTS users (
    uid INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    user_type TINYINT NOT NULL CHECK(user_type BETWEEN 0 and 2), -- 0=Admin, 1=Instructor, 2=Student
    status INT DEFAULT 0, -- 0=Active, 1=Suspended, 2=Locked
    failed_attempts INT DEFAULT 0
) ENGINE=InnoDB;

-- Table to store password reset requests
CREATE TABLE IF NOT EXISTS password_requests (
    req_id INT PRIMARY KEY AUTO_INCREMENT,
    uid INT NOT NULL,
    new_password_hash VARCHAR(255) NOT NULL,
    request_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (uid) REFERENCES users(uid) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ==========================================
-- 2. ERP DATABASE (Academic Data)
-- ==========================================
CREATE DATABASE IF NOT EXISTS erp;
USE erp;

CREATE TABLE IF NOT EXISTS students (
    uid INT PRIMARY KEY,
    roll VARCHAR(50) UNIQUE NOT NULL,
    program VARCHAR(100) NOT NULL,
    year VARCHAR(10) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS instructors (
    uid INT PRIMARY KEY,
    department VARCHAR(100) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS courses (
    cid INT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(20) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    credits INT NOT NULL CHECK (credits > 0),
    instructor_id INT NOT NULL,
    section VARCHAR(10) NOT NULL,
    seats INT NOT NULL CHECK (seats > 0),
    INDEX idx_code (code),
    INDEX idx_instructor (instructor_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS timings (
    tid INT PRIMARY KEY AUTO_INCREMENT,
    course_id INT NOT NULL,
    day_of_week TINYINT NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_time TIME NOT NULL,
    duration TIME NOT NULL,
    FOREIGN KEY (course_id) REFERENCES courses(cid) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS components (
    cpid INT PRIMARY KEY AUTO_INCREMENT,
    course_id INT NOT NULL,
    name VARCHAR(100) NOT NULL,
    max_marks FLOAT NOT NULL,
    weightage FLOAT NOT NULL,
    FOREIGN KEY (course_id) REFERENCES courses(cid) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS enrollments (
    enrollment_id INT PRIMARY KEY AUTO_INCREMENT,
    student_id INT NOT NULL,
    course_id INT NOT NULL,
    enrollment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES students(uid) ON DELETE CASCADE,
    FOREIGN KEY (course_id) REFERENCES courses(cid) ON DELETE CASCADE,
    UNIQUE KEY unique_enrollment (student_id, course_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS scores (
    score_id INT PRIMARY KEY AUTO_INCREMENT,
    student_id INT NOT NULL,
    component_id INT NOT NULL,
    score FLOAT NOT NULL,
    FOREIGN KEY (student_id) REFERENCES students(uid) ON DELETE CASCADE,
    FOREIGN KEY (component_id) REFERENCES components(cpid) ON DELETE CASCADE,
    UNIQUE KEY unique_score (student_id, component_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS settings (
    setting_id INT PRIMARY KEY AUTO_INCREMENT,
    setting_key VARCHAR(100) UNIQUE NOT NULL,
    setting_value TEXT NOT NULL
) ENGINE=InnoDB;

-- ==========================================
-- 3. VIEWS
-- ==========================================
CREATE OR REPLACE VIEW student_enrollments AS
SELECT s.uid, s.roll, u.username, c.code AS course_code, c.name AS course_name, c.credits, e.enrollment_date
FROM erp.students s
JOIN auth_db.users u ON s.uid = u.uid
JOIN erp.enrollments e ON s.uid = e.student_id
JOIN erp.courses c ON e.course_id = c.cid;

-- ==========================================
-- 4. SEED DATA
-- ==========================================
INSERT INTO settings (setting_key, setting_value) VALUES
('maintenance_mode', 'false'), ('max_enrollment_credits', '24'), ('max_enrollment_courses', '8')
ON DUPLICATE KEY UPDATE setting_value=setting_value;

