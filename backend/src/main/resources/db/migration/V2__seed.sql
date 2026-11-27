-- V2 seed data for development and demos. All users have password: Password123!
INSERT INTO faculties (name) VALUES ('Engineering'), ('Science');
INSERT INTO departments (faculty_id, name) VALUES
 ((SELECT id FROM faculties WHERE name='Engineering'), 'Software Engineering'),
 ((SELECT id FROM faculties WHERE name='Engineering'), 'Computer Engineering'),
 ((SELECT id FROM faculties WHERE name='Science'),     'Chemistry');

INSERT INTO users (full_name, email, password_hash, university_id, faculty_id, department_id, role, status) VALUES
 ('System Admin',   'admin@univ.edu',    '$2b$10$De1MPs0al9Rl8Z.oQDT/a.YYwQPcO0a4mPvY/QUSInyAuArG3esly', 'U0001', (SELECT id FROM faculties WHERE name='Engineering'), (SELECT id FROM departments WHERE name='Software Engineering'), 'SYSTEM_ADMIN', 'ACTIVE'),
 ('Lab Admin SE',   'labadmin@univ.edu', '$2b$10$De1MPs0al9Rl8Z.oQDT/a.YYwQPcO0a4mPvY/QUSInyAuArG3esly', 'U0002', (SELECT id FROM faculties WHERE name='Engineering'), (SELECT id FROM departments WHERE name='Software Engineering'), 'LAB_ADMIN',    'ACTIVE'),
 ('Dr. Faculty',    'faculty@univ.edu',  '$2b$10$De1MPs0al9Rl8Z.oQDT/a.YYwQPcO0a4mPvY/QUSInyAuArG3esly', 'U0003', (SELECT id FROM faculties WHERE name='Engineering'), (SELECT id FROM departments WHERE name='Software Engineering'), 'FACULTY',      'ACTIVE'),
 ('Student One',    'student1@univ.edu', '$2b$10$De1MPs0al9Rl8Z.oQDT/a.YYwQPcO0a4mPvY/QUSInyAuArG3esly', 'S0001', (SELECT id FROM faculties WHERE name='Engineering'), (SELECT id FROM departments WHERE name='Software Engineering'), 'STUDENT',      'ACTIVE'),
 ('Student Two',    'student2@univ.edu', '$2b$10$De1MPs0al9Rl8Z.oQDT/a.YYwQPcO0a4mPvY/QUSInyAuArG3esly', 'S0002', (SELECT id FROM faculties WHERE name='Engineering'), (SELECT id FROM departments WHERE name='Computer Engineering'), 'STUDENT',     'ACTIVE'),
 ('Blocked Student','blocked@univ.edu',  '$2b$10$De1MPs0al9Rl8Z.oQDT/a.YYwQPcO0a4mPvY/QUSInyAuArG3esly', 'S0003', (SELECT id FROM faculties WHERE name='Science'),     (SELECT id FROM departments WHERE name='Chemistry'),            'STUDENT',      'BLOCKED');

INSERT INTO resources (type, name, description, department_id, location, capacity, status, lab_number, lab_supervisor, available_workstations, supported_activities) VALUES
 ('LABORATORY','SE Lab 1','General software lab',(SELECT id FROM departments WHERE name='Software Engineering'),'Building A, Floor 1',30,'AVAILABLE','SE-101','Dr. Faculty',30,'Programming, Testing');
INSERT INTO resources (type, name, description, department_id, location, capacity, status, computer_specifications, installed_software, operating_system) VALUES
 ('COMPUTER_WORKSTATION','Workstation WS-01','High-end dev machine',(SELECT id FROM departments WHERE name='Software Engineering'),'Building A, Floor 1',1,'AVAILABLE','Intel i7, 32 GB RAM, 1 TB SSD','IntelliJ, Docker, PostgreSQL','Ubuntu 24.04');
INSERT INTO resources (type, name, description, department_id, location, capacity, status, equipment_model, equipment_serial_number, usage_instructions, required_training) VALUES
 ('SCIENTIFIC_EQUIPMENT','Oscilloscope OSC-200','Digital oscilloscope',(SELECT id FROM departments WHERE name='Computer Engineering'),'Building B, Lab 4',1,'AVAILABLE','OSC-200','SN-0002001','Read the manual before use','Basic lab safety'),
 ('SCIENTIFIC_EQUIPMENT','Spectrometer SP-9','Under repair',(SELECT id FROM departments WHERE name='Chemistry'),'Building C, Lab 2',1,'UNDER_MAINTENANCE','SP-9','SN-0009001','Supervisor present','Chemical handling');
INSERT INTO resources (type, name, description, department_id, location, capacity, status, room_number, seating_capacity, available_facilities) VALUES
 ('MEETING_ROOM','Meeting Room M-12','Project meetings',(SELECT id FROM departments WHERE name='Software Engineering'),'Building A, Floor 2',12,'AVAILABLE','M-12',12,'Projector, Whiteboard');
INSERT INTO resources (type, name, description, department_id, location, capacity, status, lab_number, available_workstations) VALUES
 ('LABORATORY','Old Lab 3','Closed lab',(SELECT id FROM departments WHERE name='Chemistry'),'Building C, Floor 1',20,'INACTIVE','CH-103',0);

-- Maintenance for the oscilloscope: tomorrow 13:00-15:00
INSERT INTO maintenance_windows (resource_id, start_time, end_time, reason, created_by)
SELECT r.id, date_trunc('day', localtimestamp) + interval '1 day 13 hours', date_trunc('day', localtimestamp) + interval '1 day 15 hours', 'Calibration', u.id
FROM resources r, users u WHERE r.name='Oscilloscope OSC-200' AND u.email='labadmin@univ.edu';

-- Sample reservations covering every status (times relative to today)
INSERT INTO reservations (resource_id, user_id, start_time, end_time, purpose, status, rejection_reason, decided_by, decided_at)
SELECT r.id, u.id, date_trunc('day', localtimestamp) + t.s, date_trunc('day', localtimestamp) + t.e, t.p, t.st, t.rr,
       CASE WHEN t.st IN ('APPROVED','REJECTED','COMPLETED') THEN (SELECT id FROM users WHERE email='labadmin@univ.edu') END,
       CASE WHEN t.st IN ('APPROVED','REJECTED','COMPLETED') THEN localtimestamp END
FROM (VALUES
 ('SE Lab 1','student1@univ.edu', interval '1 day 10 hours',  interval '1 day 12 hours', 'Project work',  'APPROVED',         NULL),
 ('SE Lab 1','student2@univ.edu', interval '1 day 11 hours',  interval '1 day 13 hours', 'Study group',   'PENDING_APPROVAL', NULL),
 ('Meeting Room M-12','faculty@univ.edu', interval '1 day 9 hours', interval '1 day 10 hours', 'Team meeting', 'PENDING_APPROVAL', NULL),
 ('Workstation WS-01','student1@univ.edu', interval '-1 day 10 hours', interval '-1 day 12 hours', 'Build tests', 'COMPLETED', NULL),
 ('Meeting Room M-12','student2@univ.edu', interval '2 days 14 hours', interval '2 days 15 hours', 'Club meeting', 'REJECTED', 'Reserved for faculty'),
 ('Oscilloscope OSC-200','student1@univ.edu', interval '3 days 10 hours', interval '3 days 11 hours', 'Lab exercise', 'CANCELLED', NULL)
) AS t(rname, email, s, e, p, st, rr)
JOIN resources r ON r.name = t.rname JOIN users u ON u.email = t.email;

INSERT INTO reservation_history (reservation_id, from_status, to_status, changed_by, note)
SELECT id, 'PENDING_APPROVAL', status, decided_by, rejection_reason FROM reservations WHERE status IN ('APPROVED','REJECTED','COMPLETED');

INSERT INTO settings (key, value) VALUES ('slot_minutes','30'), ('max_booking_hours','4'), ('same_day_only','true');
