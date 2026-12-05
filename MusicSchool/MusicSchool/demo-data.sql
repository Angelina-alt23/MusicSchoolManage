INSERT INTO teachers(first_name,last_name,phone,email,specialty,hire_date) VALUES
('Олена','Литвин','+380671200001','lytvyn@example.com','Фортепіано',CURRENT_DATE-400),
('Максим','Гончар','+380671200002','honchar@example.com','Гітара',CURRENT_DATE-300),
('Софія','Коваль','+380671200003','koval@example.com','Скрипка',CURRENT_DATE-200);
INSERT INTO users(username,password_hash,role,teacher_id) VALUES
('admin','DEMO','Admin',NULL),('teacher','DEMO','Teacher',1),('teacher2','DEMO','Teacher',2);
INSERT INTO students(first_name,last_name,birth_date,phone,guardian_name,guardian_phone,enrollment_date) VALUES
('Анна','Мельник','2012-05-14','+380671300001','Ірина Мельник','+380671400001',CURRENT_DATE-100),
('Данило','Бондар','2011-09-08','+380671300002','Олег Бондар','+380671400002',CURRENT_DATE-95),
('Марія','Савчук','2013-02-17','+380671300003','Наталія Савчук','+380671400003',CURRENT_DATE-90),
('Артем','Романенко','2010-07-23','+380671300004','Віра Романенко','+380671400004',CURRENT_DATE-80),
('Єва','Ткаченко','2014-11-02','+380671300005','Андрій Ткаченко','+380671400005',CURRENT_DATE-75),
('Назар','Шевченко','2012-04-30','+380671300006','Оксана Шевченко','+380671400006',CURRENT_DATE-70);
INSERT INTO courses(course_name,instrument_type,skill_level,duration_months,tuition_fee,description) VALUES
('Перші клавіші','Фортепіано','Beginner',9,1800,'Основи гри, нотна грамота та слух.'),
('Гітара: власний ритм','Гітара','Beginner',6,1600,'Акорди, ритм і перші мелодії.'),
('Скрипка: наступний крок','Скрипка','Intermediate',9,2200,'Ансамбль, техніка та виразність.'),
('Фортепіано соло','Фортепіано','Advanced',9,2600,'Індивідуальна робота над репертуаром.');
INSERT INTO classrooms(room_name,capacity,floor_number,equipment_description) VALUES
('101 · Клавішна',8,1,'Фортепіано, цифрові клавіші, метроном.'),
('102 · Струнна',8,1,'Гітари, пюпітри, підсилювач.'),
('201 · Камерна',4,2,'Пюпітри, фортепіано для акомпанементу.');
INSERT INTO study_groups(course_id,teacher_id,group_name,study_format,max_students,start_date,end_date,status) VALUES
(1,1,'Клавіші / А','Group',6,CURRENT_DATE-60,CURRENT_DATE+180,'Active'),
(2,2,'Гітара / старт','Group',6,CURRENT_DATE-60,CURRENT_DATE+120,'Active'),
(3,3,'Струнний ансамбль','Group',4,CURRENT_DATE-60,CURRENT_DATE+180,'Active'),
(4,1,'Соло / Анна','Individual',1,CURRENT_DATE-60,CURRENT_DATE+180,'Active');
INSERT INTO enrollments(student_id,group_id,enrollment_date,agreed_monthly_fee) VALUES
(1,1,CURRENT_DATE-60,1800),(2,1,CURRENT_DATE-60,1700),
(3,2,CURRENT_DATE-60,1600),(4,2,CURRENT_DATE-60,1600),
(5,3,CURRENT_DATE-60,2200),(6,3,CURRENT_DATE-60,2100),
(1,4,CURRENT_DATE-60,2500);
INSERT INTO lessons(group_id,classroom_id,lesson_date,start_time,end_time,lesson_status,topic) VALUES
(1,1,CURRENT_DATE-7,'10:00','10:45','Completed','Ритм і тривалості'),
(2,2,CURRENT_DATE-7,'11:00','11:45','Completed','Перші акорди'),
(3,3,CURRENT_DATE-7,'12:00','12:45','Completed','Ансамблеве слухання'),
(1,1,CURRENT_DATE,'10:00','10:45','Planned','Мелодія двома руками'),
(2,2,CURRENT_DATE,'11:00','11:45','Planned','Ритмічний супровід'),
(3,3,CURRENT_DATE,'12:00','12:45','Planned','Робота над штрихами'),
(4,1,CURRENT_DATE,'14:00','14:45','Planned','Індивідуальний репертуар'),
(1,1,CURRENT_DATE+2,'10:00','10:45','Planned','Читання з аркуша'),
(2,2,CURRENT_DATE+2,'11:00','11:45','Planned','Мелодія та бас'),
(3,3,CURRENT_DATE+2,'12:00','12:45','Planned','Динамічні відтінки');
INSERT INTO attendance(lesson_id,student_id,attendance_status,comment) VALUES
(1,1,'Present','Упевнено працює з ритмом'),(1,2,'Excused','За заявою представника'),
(2,3,'Present',NULL),(2,4,'Absent',NULL),(3,5,'Present',NULL);
INSERT INTO payments(enrollment_id,billing_month,payment_date,amount,payment_method,payment_status,receipt_number) VALUES
(1,date_trunc('month',CURRENT_DATE)::date,CURRENT_DATE-2,1800,'Card','Confirmed','MS-001'),
(2,date_trunc('month',CURRENT_DATE)::date,CURRENT_DATE-1,1700,'Cash','Confirmed','MS-002'),
(3,date_trunc('month',CURRENT_DATE)::date,CURRENT_DATE-1,1600,'Transfer','Confirmed','MS-003'),
(4,date_trunc('month',CURRENT_DATE)::date,CURRENT_DATE,1600,'Card','Pending','MS-004'),
(5,date_trunc('month',CURRENT_DATE)::date,CURRENT_DATE,2200,'Cash','Confirmed','MS-005'),
(6,date_trunc('month',CURRENT_DATE)::date,CURRENT_DATE,2100,'Transfer','Refunded','MS-006');
INSERT INTO instruments(inventory_code,instrument_name,instrument_type,condition_status,acquisition_date,notes) VALUES
('MS-G-001','Гітара Yamaha C40','Гітара','Good',CURRENT_DATE-300,'Чохол у комплекті'),
('MS-V-001','Скрипка Stentor 1/2','Скрипка','Excellent',CURRENT_DATE-200,'Смичок і футляр'),
('MS-K-001','Клавіші Yamaha PSR','Клавішні','Good',CURRENT_DATE-400,NULL),
('MS-G-002','Гітара класична 3/4','Гітара','Repair',CURRENT_DATE-500,'Потрібна заміна кілка'),
('MS-V-002','Скрипка 3/4','Скрипка','Good',CURRENT_DATE-250,NULL);
INSERT INTO instrument_loans(instrument_id,student_id,issue_date,due_date,return_date,condition_on_issue,condition_on_return) VALUES
(1,3,CURRENT_DATE-20,CURRENT_DATE+10,NULL,'Справний, чохол у комплекті',NULL),
(2,5,CURRENT_DATE-30,CURRENT_DATE-2,NULL,'Без пошкоджень',NULL),
(3,1,CURRENT_DATE-40,CURRENT_DATE-10,CURRENT_DATE-12,'Справний','Без змін');
