CREATE TABLE Students (
    student_id SERIAL PRIMARY KEY,
    first_name VARCHAR(60) NOT NULL,
    last_name VARCHAR(60) NOT NULL,
    birth_date DATE,
    phone VARCHAR(20),
    email VARCHAR(120),
    guardian_name VARCHAR(120),
    guardian_phone VARCHAR(20),
    enrollment_date DATE NOT NULL DEFAULT CURRENT_DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'Active'
        CHECK (status IN ('Active','Paused','Graduated'))
);

CREATE TABLE Teachers (
    teacher_id SERIAL PRIMARY KEY,
    first_name VARCHAR(60) NOT NULL,
    last_name VARCHAR(60) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(120),
    specialty VARCHAR(100) NOT NULL,
    hire_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'Active'
        CHECK (status IN ('Active','OnLeave','Inactive'))
);

CREATE TABLE Courses (
    course_id SERIAL PRIMARY KEY,
    course_name VARCHAR(120) NOT NULL,
    instrument_type VARCHAR(80) NOT NULL,
    skill_level VARCHAR(25) NOT NULL
        CHECK (skill_level IN ('Beginner','Intermediate','Advanced')),
    duration_months INT NOT NULL CHECK (duration_months > 0),
    tuition_fee NUMERIC(10,2) NOT NULL CHECK (tuition_fee >= 0),
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE Study_Groups (
    group_id SERIAL PRIMARY KEY,
    course_id INT NOT NULL REFERENCES Courses(course_id),
    teacher_id INT NOT NULL REFERENCES Teachers(teacher_id),
    group_name VARCHAR(100) NOT NULL UNIQUE,
    study_format VARCHAR(20) NOT NULL
        CHECK (study_format IN ('Individual','Group')),
    max_students INT NOT NULL CHECK (max_students > 0),
    start_date DATE NOT NULL,
    end_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'Planned'
        CHECK (status IN ('Planned','Active','Completed','Cancelled')),
    CHECK (end_date IS NULL OR end_date >= start_date),
    CHECK (study_format <> 'Individual' OR max_students = 1)
);

CREATE TABLE Enrollments (
    enrollment_id SERIAL PRIMARY KEY,
    student_id INT NOT NULL REFERENCES Students(student_id),
    group_id INT NOT NULL REFERENCES Study_Groups(group_id),
    enrollment_date DATE NOT NULL DEFAULT CURRENT_DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'Active'
        CHECK (status IN ('Active','Paused','Completed','Withdrawn')),
    agreed_monthly_fee NUMERIC(10,2) NOT NULL
        CHECK (agreed_monthly_fee >= 0),
    UNIQUE (student_id, group_id)
);

CREATE TABLE Classrooms (
    classroom_id SERIAL PRIMARY KEY,
    room_name VARCHAR(70) NOT NULL UNIQUE,
    capacity INT NOT NULL CHECK (capacity > 0),
    floor_number INT,
    equipment_description TEXT,
    is_available BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE Lessons (
    lesson_id SERIAL PRIMARY KEY,
    group_id INT NOT NULL REFERENCES Study_Groups(group_id),
    classroom_id INT NOT NULL REFERENCES Classrooms(classroom_id),
    lesson_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    lesson_status VARCHAR(20) NOT NULL DEFAULT 'Planned'
        CHECK (lesson_status IN ('Planned','Completed','Cancelled')),
    topic VARCHAR(160),
    CHECK (end_time > start_time),
    UNIQUE (group_id, lesson_date, start_time),
    UNIQUE (classroom_id, lesson_date, start_time)
);

CREATE TABLE Attendance (
    attendance_id SERIAL PRIMARY KEY,
    lesson_id INT NOT NULL REFERENCES Lessons(lesson_id) ON DELETE CASCADE,
    student_id INT NOT NULL REFERENCES Students(student_id),
    attendance_status VARCHAR(20) NOT NULL
        CHECK (attendance_status IN ('Present','Absent','Excused')),
    comment TEXT,
    marked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (lesson_id, student_id)
);

CREATE TABLE Payments (
    payment_id SERIAL PRIMARY KEY,
    enrollment_id INT NOT NULL REFERENCES Enrollments(enrollment_id),
    billing_month DATE NOT NULL,
    payment_date DATE NOT NULL DEFAULT CURRENT_DATE,
    amount NUMERIC(10,2) NOT NULL CHECK (amount > 0),
    payment_method VARCHAR(20) NOT NULL
        CHECK (payment_method IN ('Cash','Card','Transfer')),
    payment_status VARCHAR(20) NOT NULL DEFAULT 'Pending'
        CHECK (payment_status IN ('Pending','Confirmed','Refunded')),
    receipt_number VARCHAR(60) UNIQUE,
    comment TEXT,
    CHECK (EXTRACT(DAY FROM billing_month) = 1)
);

CREATE TABLE Instruments (
    instrument_id SERIAL PRIMARY KEY,
    inventory_code VARCHAR(40) NOT NULL UNIQUE,
    instrument_name VARCHAR(120) NOT NULL,
    instrument_type VARCHAR(80) NOT NULL,
    condition_status VARCHAR(25) NOT NULL
        CHECK (condition_status IN ('Excellent','Good','Repair','Retired')),
    acquisition_date DATE,
    notes TEXT
);

CREATE TABLE Instrument_Loans (
    loan_id SERIAL PRIMARY KEY,
    instrument_id INT NOT NULL REFERENCES Instruments(instrument_id),
    student_id INT NOT NULL REFERENCES Students(student_id),
    issue_date DATE NOT NULL,
    due_date DATE NOT NULL,
    return_date DATE,
    condition_on_issue VARCHAR(100),
    condition_on_return VARCHAR(100),
    CHECK (due_date >= issue_date),
    CHECK (return_date IS NULL OR return_date >= issue_date)
);

CREATE TABLE Users (
    user_id SERIAL PRIMARY KEY,
    username VARCHAR(60) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('Admin','Teacher')),
    teacher_id INT UNIQUE REFERENCES Teachers(teacher_id),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (role <> 'Teacher' OR teacher_id IS NOT NULL)
);

CREATE INDEX idx_students_last_name ON Students(last_name);
CREATE INDEX idx_students_status ON Students(status);
CREATE INDEX idx_teachers_specialty ON Teachers(specialty);
CREATE INDEX idx_courses_instrument ON Courses(instrument_type);
CREATE INDEX idx_groups_course ON Study_Groups(course_id);
CREATE INDEX idx_groups_teacher ON Study_Groups(teacher_id);
CREATE INDEX idx_enrollments_student ON Enrollments(student_id);

CREATE INDEX idx_enrollments_group ON Enrollments(group_id);
CREATE INDEX idx_lessons_date ON Lessons(lesson_date);
CREATE INDEX idx_lessons_group ON Lessons(group_id);
CREATE INDEX idx_attendance_student ON Attendance(student_id);
CREATE INDEX idx_payments_enrollment ON Payments(enrollment_id);
CREATE INDEX idx_payments_month ON Payments(billing_month);
CREATE INDEX idx_loans_student ON Instrument_Loans(student_id);

CREATE UNIQUE INDEX uq_open_instrument_loan ON Instrument_Loans(instrument_id)
    WHERE return_date IS NULL;
CREATE INDEX idx_users_teacher ON Users(teacher_id);
