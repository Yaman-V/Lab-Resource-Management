-- V1 foundation schema (owner: PM). Never edit after merge; add new migrations instead.
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE faculties (
  id   BIGSERIAL PRIMARY KEY,
  name VARCHAR(120) NOT NULL UNIQUE
);
CREATE TABLE departments (
  id         BIGSERIAL PRIMARY KEY,
  faculty_id BIGINT NOT NULL REFERENCES faculties(id),
  name       VARCHAR(120) NOT NULL,
  UNIQUE (faculty_id, name)
);

CREATE TABLE users (
  id            BIGSERIAL PRIMARY KEY,
  full_name     VARCHAR(150) NOT NULL,
  email         VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  university_id VARCHAR(30)  NOT NULL UNIQUE,
  faculty_id    BIGINT NOT NULL REFERENCES faculties(id),
  department_id BIGINT NOT NULL REFERENCES departments(id),
  role   VARCHAR(20) NOT NULL CHECK (role IN ('STUDENT','FACULTY','LAB_ADMIN','SYSTEM_ADMIN')),
  status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','BLOCKED')),
  deleted    BOOLEAN   NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP NOT NULL DEFAULT now()
);

-- One table for all resource types (JPA SINGLE_TABLE, discriminator = type).
-- Type-specific columns are NULL for other types.
CREATE TABLE resources (
  id            BIGSERIAL PRIMARY KEY,
  type          VARCHAR(25) NOT NULL CHECK (type IN ('LABORATORY','COMPUTER_WORKSTATION','SCIENTIFIC_EQUIPMENT','MEETING_ROOM')),
  name          VARCHAR(150) NOT NULL,
  description   TEXT,
  department_id BIGINT NOT NULL REFERENCES departments(id),
  location      VARCHAR(200),
  capacity      INT CHECK (capacity IS NULL OR capacity > 0),
  status        VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
                CHECK (status IN ('AVAILABLE','UNAVAILABLE','UNDER_MAINTENANCE','INACTIVE')),
  open_time     TIME NOT NULL DEFAULT '08:00',
  close_time    TIME NOT NULL DEFAULT '18:00',
  image_path    VARCHAR(255),
  deleted       BOOLEAN NOT NULL DEFAULT FALSE,
  created_at    TIMESTAMP NOT NULL DEFAULT now(),
  -- LABORATORY
  lab_number VARCHAR(30), lab_supervisor VARCHAR(150), available_workstations INT, supported_activities TEXT,
  -- COMPUTER_WORKSTATION
  computer_specifications TEXT, installed_software TEXT, operating_system VARCHAR(100),
  -- SCIENTIFIC_EQUIPMENT
  equipment_model VARCHAR(100), equipment_serial_number VARCHAR(100), usage_instructions TEXT, required_training TEXT,
  -- MEETING_ROOM
  room_number VARCHAR(30), seating_capacity INT, available_facilities TEXT,
  CHECK (open_time < close_time)
);
CREATE INDEX idx_resources_dept_type ON resources (department_id, type);

CREATE TABLE reservations (
  id               BIGSERIAL PRIMARY KEY,
  resource_id      BIGINT NOT NULL REFERENCES resources(id),
  user_id          BIGINT NOT NULL REFERENCES users(id),
  start_time       TIMESTAMP NOT NULL,
  end_time         TIMESTAMP NOT NULL,
  purpose          TEXT,
  status           VARCHAR(20) NOT NULL DEFAULT 'PENDING_APPROVAL'
                   CHECK (status IN ('PENDING_APPROVAL','APPROVED','REJECTED','CANCELLED','COMPLETED')),
  rejection_reason TEXT,
  decided_by       BIGINT REFERENCES users(id),
  decided_at       TIMESTAMP,
  created_at       TIMESTAMP NOT NULL DEFAULT now(),
  CHECK (end_time > start_time),
  CHECK (status <> 'REJECTED' OR rejection_reason IS NOT NULL)
);
CREATE INDEX idx_res_resource_time ON reservations (resource_id, start_time);
CREATE INDEX idx_res_user ON reservations (user_id);

-- DB-level guarantee: two APPROVED reservations of one resource can never overlap ([start,end) ranges).
-- Pending requests may overlap (assumption A4). If the instructor says Pending must not overlap either,
-- replace the predicate with: status IN ('PENDING_APPROVAL','APPROVED') in a NEW migration.
ALTER TABLE reservations ADD CONSTRAINT no_overlap_approved
  EXCLUDE USING gist (resource_id WITH =, tsrange(start_time, end_time) WITH &&)
  WHERE (status = 'APPROVED');

CREATE TABLE maintenance_windows (
  id          BIGSERIAL PRIMARY KEY,
  resource_id BIGINT NOT NULL REFERENCES resources(id),
  start_time  TIMESTAMP NOT NULL,
  end_time    TIMESTAMP NOT NULL,
  reason      TEXT,
  created_by  BIGINT REFERENCES users(id),
  created_at  TIMESTAMP NOT NULL DEFAULT now(),
  CHECK (end_time > start_time)
);
CREATE INDEX idx_maint_resource_time ON maintenance_windows (resource_id, start_time);

CREATE TABLE reservation_history (
  id             BIGSERIAL PRIMARY KEY,
  reservation_id BIGINT NOT NULL REFERENCES reservations(id),
  from_status    VARCHAR(20),
  to_status      VARCHAR(20) NOT NULL,
  changed_by     BIGINT REFERENCES users(id),
  note           TEXT,
  changed_at     TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX idx_hist_reservation ON reservation_history (reservation_id);

CREATE TABLE settings (
  key   VARCHAR(60) PRIMARY KEY,
  value VARCHAR(200) NOT NULL
);
