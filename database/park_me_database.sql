DROP DATABASE IF EXISTS park_me;
CREATE DATABASE park_me
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE park_me;


CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'USER') NOT NULL DEFAULT 'USER',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_users_username_role UNIQUE (username, role),
    CONSTRAINT chk_users_username_nonempty CHECK (CHAR_LENGTH(TRIM(username)) > 0),
    CONSTRAINT chk_users_password_nonempty CHECK (CHAR_LENGTH(password) > 0)
) ENGINE=InnoDB;

CREATE TABLE vehicle_types (
    vehicle_type_id INT AUTO_INCREMENT PRIMARY KEY,
    type_name VARCHAR(20) NOT NULL,
    slot_prefix VARCHAR(5) NOT NULL,
    capacity INT NOT NULL,
    basic_fee INT NOT NULL,
    fee_per_hour INT NOT NULL,
    CONSTRAINT uq_vehicle_types_name UNIQUE (type_name),
    CONSTRAINT uq_vehicle_types_prefix UNIQUE (slot_prefix),
    CONSTRAINT chk_vehicle_types_capacity CHECK (capacity >= 1),
    CONSTRAINT chk_vehicle_types_basic_fee CHECK (basic_fee >= 0),
    CONSTRAINT chk_vehicle_types_hourly_fee CHECK (fee_per_hour >= 0)
) ENGINE=InnoDB;

CREATE TABLE registration_areas (
    area_id INT AUTO_INCREMENT PRIMARY KEY,
    area_name VARCHAR(50) NOT NULL,
    CONSTRAINT uq_registration_areas_name UNIQUE (area_name)
) ENGINE=InnoDB;

CREATE TABLE registration_initials (
    initial_id INT AUTO_INCREMENT PRIMARY KEY,
    initial_code VARCHAR(10) NOT NULL,
    CONSTRAINT uq_registration_initials_code UNIQUE (initial_code)
) ENGINE=InnoDB;

CREATE TABLE vehicles (
    vehicle_id INT AUTO_INCREMENT PRIMARY KEY,
    registration_no VARCHAR(80) NOT NULL,
    area_id INT NOT NULL,
    initial_id INT NOT NULL,
    plate_number CHAR(6) NOT NULL,
    vehicle_type_id INT NOT NULL,
    first_seen_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_vehicles_registration UNIQUE (registration_no),
    CONSTRAINT uq_vehicles_plate_parts UNIQUE (area_id, initial_id, plate_number),
    CONSTRAINT chk_vehicles_plate_digits CHECK (plate_number REGEXP '^[0-9]{6}$'),
    CONSTRAINT fk_vehicles_area
        FOREIGN KEY (area_id) REFERENCES registration_areas(area_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_vehicles_initial
        FOREIGN KEY (initial_id) REFERENCES registration_initials(initial_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_vehicles_type
        FOREIGN KEY (vehicle_type_id) REFERENCES vehicle_types(vehicle_type_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE parking_slots (
    slot_id VARCHAR(20) PRIMARY KEY,
    vehicle_type_id INT NOT NULL,
    slot_number INT NOT NULL,
    is_occupied BOOLEAN NOT NULL DEFAULT FALSE,
    current_vehicle_id INT NULL,
    CONSTRAINT uq_slots_type_number UNIQUE (vehicle_type_id, slot_number),
    CONSTRAINT uq_slots_current_vehicle UNIQUE (current_vehicle_id),
    CONSTRAINT chk_slots_number CHECK (slot_number >= 1),
    CONSTRAINT fk_slots_vehicle_type
        FOREIGN KEY (vehicle_type_id) REFERENCES vehicle_types(vehicle_type_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_slots_current_vehicle
        FOREIGN KEY (current_vehicle_id) REFERENCES vehicles(vehicle_id)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE parking_records (
    record_id INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id INT NOT NULL,
    vehicle_type_id INT NOT NULL,
    slot_id VARCHAR(20) NULL,
    in_time DATETIME NOT NULL,
    out_time DATETIME NULL,
    bill INT NULL,
    status ENUM('PARKED', 'CHECKED_OUT') NOT NULL DEFAULT 'PARKED',
    CONSTRAINT chk_records_bill CHECK (bill IS NULL OR bill >= 0),
    CONSTRAINT chk_records_time_order CHECK (out_time IS NULL OR out_time >= in_time),
    CONSTRAINT chk_records_status_consistency CHECK (
        (status = 'PARKED' AND out_time IS NULL AND bill IS NULL)
        OR
        (status = 'CHECKED_OUT' AND out_time IS NOT NULL AND bill IS NOT NULL)
    ),
    CONSTRAINT fk_records_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES vehicles(vehicle_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_records_vehicle_type
        FOREIGN KEY (vehicle_type_id) REFERENCES vehicle_types(vehicle_type_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_records_slot
        FOREIGN KEY (slot_id) REFERENCES parking_slots(slot_id)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE INDEX idx_records_status ON parking_records (status);
CREATE INDEX idx_records_in_time ON parking_records (in_time);
CREATE INDEX idx_records_out_time ON parking_records (out_time);
CREATE INDEX idx_records_vehicle_status ON parking_records (vehicle_id, status);
CREATE INDEX idx_slots_type_occupied ON parking_slots (vehicle_type_id, is_occupied);

INSERT INTO users (username, password, role) VALUES
    ('admin', 'admin', 'ADMIN'),
    ('operator1', 'Pass@123', 'USER'),
    ('operator2', 'Park@456', 'USER');


INSERT INTO vehicle_types (vehicle_type_id, type_name, slot_prefix, capacity, basic_fee, fee_per_hour) VALUES
    (1, 'Car',   'C',  20, 10, 15),
    (2, 'Truck', 'T',  35, 20, 30),
    (3, 'Bus',   'BU', 25, 25, 20),
    (4, 'Bike',  'B',  10,  5, 10);

INSERT INTO registration_areas (area_name) VALUES

    ('B.BARIA'),
    ('BAGERHAT'),
    ('BANDARBAN'),
    ('BARGONA'),
    ('BARISAL'),
    ('BARISAL METRO'),
    ('BHOLA'),
    ('BOGRA'),
    ('CHANDPUR'),
    ('CHATTA METRO'),
    ('CHITTAGONG'),
    ('CHUADANGA'),
    ('COMILLA'),
    ('COXS BAZAR'),
    ('DHAKA'),
    ('DHAKA METRO'),
    ('DINAJPUR'),
    ('FARIDPUR'),
    ('FENI'),
    ('GAIBANDHA'),
    ('GAZIPUR'),
    ('GOPALGANJ'),
    ('HABIGANJ'),
    ('JAMALPUR'),
    ('JESSORE'),
    ('JHALAKATI'),
    ('JHENAIDAH'),
    ('JOYPURHAT'),
    ('KHAGRACHARI'),
    ('KHULNA'),
    ('KHULNA METRO'),
    ('KISHOREGANJ'),
    ('KURIGRAM'),
    ('KUSHTIA'),
    ('LALMONIRHAT'),
    ('LAXMIPUR'),
    ('MADARIPUR'),
    ('MAGURA'),
    ('MANIKGONJ'),
    ('MEHARPUR'),
    ('MOULAVIBAZAR'),
    ('MUNSHIGANJ'),
    ('MYMENSINGH'),
    ('NAOGAON'),
    ('NARAIL'),
    ('NARAYANGANJ'),
    ('NARSHINGDI'),
    ('NATORE'),
    ('NAWABGANJ'),
    ('NETROKONA'),
    ('NILPHAMARI'),
    ('NOAKHALI'),
    ('PABNA'),
    ('PANCHAGAR'),
    ('PATUAKHALI'),
    ('PIROJPUR'),
    ('RAJBARI'),
    ('RAJSHAHI'),
    ('RAJSHAHI METRO'),
    ('RANGAMATI'),
    ('RANGPUR'),
    ('RANGPUR METRO'),
    ('SATKHIRA'),
    ('SERAJGONJ'),
    ('SHARIATPUR'),
    ('SHERPUR'),
    ('SUNAMGANJ'),
    ('SYLHET'),
    ('SYLHET METRO'),
    ('TANGAIL'),
    ('THAKURGAON');

INSERT INTO registration_initials (initial_code) VALUES

    ('A'),
    ('AU'),
    ('BA'),
    ('BHA'),
    ('CAA'),
    ('CHA'),
    ('DA'),
    ('DHA'),
    ('DWA'),
    ('E'),
    ('FA'),
    ('GA'),
    ('GHA'),
    ('HA'),
    ('JA'),
    ('JHA'),
    ('KA'),
    ('KHA'),
    ('LA'),
    ('MA'),
    ('NA'),
    ('PA'),
    ('RA'),
    ('SA'),
    ('SHA'),
    ('TA'),
    ('TAW'),
    ('THA'),
    ('TWA'),
    ('U'),
    ('WUA'),
    ('ZA');

INSERT INTO parking_slots (slot_id, vehicle_type_id, slot_number, is_occupied, current_vehicle_id) VALUES

    ('C1', 1, 1, FALSE, NULL),
    ('C2', 1, 2, FALSE, NULL),
    ('C3', 1, 3, FALSE, NULL),
    ('C4', 1, 4, FALSE, NULL),
    ('C5', 1, 5, FALSE, NULL),
    ('C6', 1, 6, FALSE, NULL),
    ('C7', 1, 7, FALSE, NULL),
    ('C8', 1, 8, FALSE, NULL),
    ('C9', 1, 9, FALSE, NULL),
    ('C10', 1, 10, FALSE, NULL),
    ('C11', 1, 11, FALSE, NULL),
    ('C12', 1, 12, FALSE, NULL),
    ('C13', 1, 13, FALSE, NULL),
    ('C14', 1, 14, FALSE, NULL),
    ('C15', 1, 15, FALSE, NULL),
    ('C16', 1, 16, FALSE, NULL),
    ('C17', 1, 17, FALSE, NULL),
    ('C18', 1, 18, FALSE, NULL),
    ('C19', 1, 19, FALSE, NULL),
    ('C20', 1, 20, FALSE, NULL),
    ('T1', 2, 1, FALSE, NULL),
    ('T2', 2, 2, FALSE, NULL),
    ('T3', 2, 3, FALSE, NULL),
    ('T4', 2, 4, FALSE, NULL),
    ('T5', 2, 5, FALSE, NULL),
    ('T6', 2, 6, FALSE, NULL),
    ('T7', 2, 7, FALSE, NULL),
    ('T8', 2, 8, FALSE, NULL),
    ('T9', 2, 9, FALSE, NULL),
    ('T10', 2, 10, FALSE, NULL),
    ('T11', 2, 11, FALSE, NULL),
    ('T12', 2, 12, FALSE, NULL),
    ('T13', 2, 13, FALSE, NULL),
    ('T14', 2, 14, FALSE, NULL),
    ('T15', 2, 15, FALSE, NULL),
    ('T16', 2, 16, FALSE, NULL),
    ('T17', 2, 17, FALSE, NULL),
    ('T18', 2, 18, FALSE, NULL),
    ('T19', 2, 19, FALSE, NULL),
    ('T20', 2, 20, FALSE, NULL),
    ('T21', 2, 21, FALSE, NULL),
    ('T22', 2, 22, FALSE, NULL),
    ('T23', 2, 23, FALSE, NULL),
    ('T24', 2, 24, FALSE, NULL),
    ('T25', 2, 25, FALSE, NULL),
    ('T26', 2, 26, FALSE, NULL),
    ('T27', 2, 27, FALSE, NULL),
    ('T28', 2, 28, FALSE, NULL),
    ('T29', 2, 29, FALSE, NULL),
    ('T30', 2, 30, FALSE, NULL),
    ('T31', 2, 31, FALSE, NULL),
    ('T32', 2, 32, FALSE, NULL),
    ('T33', 2, 33, FALSE, NULL),
    ('T34', 2, 34, FALSE, NULL),
    ('T35', 2, 35, FALSE, NULL),
    ('BU1', 3, 1, FALSE, NULL),
    ('BU2', 3, 2, FALSE, NULL),
    ('BU3', 3, 3, FALSE, NULL),
    ('BU4', 3, 4, FALSE, NULL),
    ('BU5', 3, 5, FALSE, NULL),
    ('BU6', 3, 6, FALSE, NULL),
    ('BU7', 3, 7, FALSE, NULL),
    ('BU8', 3, 8, FALSE, NULL),
    ('BU9', 3, 9, FALSE, NULL),
    ('BU10', 3, 10, FALSE, NULL),
    ('BU11', 3, 11, FALSE, NULL),
    ('BU12', 3, 12, FALSE, NULL),
    ('BU13', 3, 13, FALSE, NULL),
    ('BU14', 3, 14, FALSE, NULL),
    ('BU15', 3, 15, FALSE, NULL),
    ('BU16', 3, 16, FALSE, NULL),
    ('BU17', 3, 17, FALSE, NULL),
    ('BU18', 3, 18, FALSE, NULL),
    ('BU19', 3, 19, FALSE, NULL),
    ('BU20', 3, 20, FALSE, NULL),
    ('BU21', 3, 21, FALSE, NULL),
    ('BU22', 3, 22, FALSE, NULL),
    ('BU23', 3, 23, FALSE, NULL),
    ('BU24', 3, 24, FALSE, NULL),
    ('BU25', 3, 25, FALSE, NULL),
    ('B1', 4, 1, FALSE, NULL),
    ('B2', 4, 2, FALSE, NULL),
    ('B3', 4, 3, FALSE, NULL),
    ('B4', 4, 4, FALSE, NULL),
    ('B5', 4, 5, FALSE, NULL),
    ('B6', 4, 6, FALSE, NULL),
    ('B7', 4, 7, FALSE, NULL),
    ('B8', 4, 8, FALSE, NULL),
    ('B9', 4, 9, FALSE, NULL),
    ('B10', 4, 10, FALSE, NULL);


INSERT INTO vehicles (registration_no, area_id, initial_id, plate_number, vehicle_type_id) VALUES
    ('DHAKA METRO GA 112233', (SELECT area_id FROM registration_areas WHERE area_name = 'DHAKA METRO'), (SELECT initial_id FROM registration_initials WHERE initial_code = 'GA'), '112233', 1),
    ('DHAKA METRO KA 445566', (SELECT area_id FROM registration_areas WHERE area_name = 'DHAKA METRO'), (SELECT initial_id FROM registration_initials WHERE initial_code = 'KA'), '445566', 1),
    ('CHATTA METRO GA 778899', (SELECT area_id FROM registration_areas WHERE area_name = 'CHATTA METRO'), (SELECT initial_id FROM registration_initials WHERE initial_code = 'GA'), '778899', 1),
    ('GAZIPUR TA 102030', (SELECT area_id FROM registration_areas WHERE area_name = 'GAZIPUR'), (SELECT initial_id FROM registration_initials WHERE initial_code = 'TA'), '102030', 2),
    ('NARAYANGANJ TA 203040', (SELECT area_id FROM registration_areas WHERE area_name = 'NARAYANGANJ'), (SELECT initial_id FROM registration_initials WHERE initial_code = 'TA'), '203040', 2),
    ('DHAKA METRO BA 556677', (SELECT area_id FROM registration_areas WHERE area_name = 'DHAKA METRO'), (SELECT initial_id FROM registration_initials WHERE initial_code = 'BA'), '556677', 3),
    ('SYLHET METRO BA 889900', (SELECT area_id FROM registration_areas WHERE area_name = 'SYLHET METRO'), (SELECT initial_id FROM registration_initials WHERE initial_code = 'BA'), '889900', 3),
    ('DHAKA METRO LA 334455', (SELECT area_id FROM registration_areas WHERE area_name = 'DHAKA METRO'), (SELECT initial_id FROM registration_initials WHERE initial_code = 'LA'), '334455', 4),
    ('DHAKA HA 667788', (SELECT area_id FROM registration_areas WHERE area_name = 'DHAKA'), (SELECT initial_id FROM registration_initials WHERE initial_code = 'HA'), '667788', 4),
    ('RAJSHAHI METRO GA 990011', (SELECT area_id FROM registration_areas WHERE area_name = 'RAJSHAHI METRO'), (SELECT initial_id FROM registration_initials WHERE initial_code = 'GA'), '990011', 1);

INSERT INTO parking_records (vehicle_id, vehicle_type_id, slot_id, in_time, out_time, bill, status) VALUES
    -- Car 1: 3h 10m -> 3 hrs -> 10 + 3*15 = 55
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'DHAKA METRO GA 112233'), 1, NULL, '2026-12-20 09:15:00', '2026-12-20 12:25:00', 55, 'CHECKED_OUT'),
    -- Car 1 repeat visit: 1h 40m -> 2 hrs -> 10 + 2*15 = 40
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'DHAKA METRO GA 112233'), 1, NULL, '2026-12-22 10:00:00', '2026-12-22 11:40:00', 40, 'CHECKED_OUT'),
    -- Car 1 third visit: 4h 05m -> 4 hrs -> 10 + 4*15 = 70
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'DHAKA METRO GA 112233'), 1, NULL, '2026-12-24 14:10:00', '2026-12-24 18:15:00', 70, 'CHECKED_OUT'),
    -- Car 2: 2h 35m -> 3 hrs -> 10 + 3*15 = 55
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'DHAKA METRO KA 445566'), 1, NULL, '2026-12-21 09:30:00', '2026-12-21 12:05:00', 55, 'CHECKED_OUT'),
    -- Car 3: 0h 20m -> 0 hrs -> 10 + 0*15 = 10
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'CHATTA METRO GA 778899'), 1, NULL, '2026-12-22 16:00:00', '2026-12-22 16:20:00', 10, 'CHECKED_OUT'),
    -- Truck 1: 5h 00m -> 5 hrs -> 20 + 5*30 = 170
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'GAZIPUR TA 102030'), 2, NULL, '2026-12-21 08:00:00', '2026-12-21 13:00:00', 170, 'CHECKED_OUT'),
    -- Truck 1 repeat visit: 2h 45m -> 3 hrs -> 20 + 3*30 = 110
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'GAZIPUR TA 102030'), 2, NULL, '2026-12-25 09:20:00', '2026-12-25 12:05:00', 110, 'CHECKED_OUT'),
    -- Bus 1: 6h 10m -> 6 hrs -> 25 + 6*20 = 145
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'DHAKA METRO BA 556677'), 3, NULL, '2026-12-23 07:30:00', '2026-12-23 13:40:00', 145, 'CHECKED_OUT'),
    -- Bike 1: 2h 15m -> 2 hrs -> 5 + 2*10 = 25
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'DHAKA METRO LA 334455'), 4, NULL, '2026-12-23 11:00:00', '2026-12-23 13:15:00', 25, 'CHECKED_OUT'),
    -- Bike 2: 3h 40m -> 4 hrs -> 5 + 4*10 = 45
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'DHAKA HA 667788'), 4, NULL, '2026-12-25 17:00:00', '2026-12-25 20:40:00', 45, 'CHECKED_OUT');

INSERT INTO parking_records (vehicle_id, vehicle_type_id, slot_id, in_time, out_time, bill, status) VALUES
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'RAJSHAHI METRO GA 990011'), 1, 'C1',  '2026-12-27 09:00:00', NULL, NULL, 'PARKED'),
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'NARAYANGANJ TA 203040'),    2, 'T1',  '2026-12-27 08:30:00', NULL, NULL, 'PARKED'),
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'SYLHET METRO BA 889900'),   3, 'BU1', '2026-12-27 10:15:00', NULL, NULL, 'PARKED'),
    ((SELECT vehicle_id FROM vehicles WHERE registration_no = 'DHAKA METRO LA 334455'),    4, 'B1',  '2026-12-27 11:00:00', NULL, NULL, 'PARKED');

UPDATE parking_slots
SET is_occupied = TRUE,
    current_vehicle_id = (SELECT vehicle_id FROM vehicles WHERE registration_no = 'RAJSHAHI METRO GA 990011')
WHERE slot_id = 'C1';

UPDATE parking_slots
SET is_occupied = TRUE,
    current_vehicle_id = (SELECT vehicle_id FROM vehicles WHERE registration_no = 'NARAYANGANJ TA 203040')
WHERE slot_id = 'T1';

UPDATE parking_slots
SET is_occupied = TRUE,
    current_vehicle_id = (SELECT vehicle_id FROM vehicles WHERE registration_no = 'SYLHET METRO BA 889900')
WHERE slot_id = 'BU1';

UPDATE parking_slots
SET is_occupied = TRUE,
    current_vehicle_id = (SELECT vehicle_id FROM vehicles WHERE registration_no = 'DHAKA METRO LA 334455')
WHERE slot_id = 'B1';

CREATE VIEW v_active_parking AS
SELECT
    pr.record_id,
    vt.type_name AS vehicle_type,
    v.registration_no,
    ra.area_name,
    pr.slot_id,
    pr.in_time,
    TIMESTAMPDIFF(MINUTE, pr.in_time, NOW()) AS minutes_parked
FROM parking_records pr
JOIN vehicles v ON pr.vehicle_id = v.vehicle_id
JOIN vehicle_types vt ON pr.vehicle_type_id = vt.vehicle_type_id
JOIN registration_areas ra ON v.area_id = ra.area_id
WHERE pr.status = 'PARKED';

CREATE VIEW v_slot_utilization AS
SELECT
    vt.type_name AS vehicle_type,
    vt.capacity AS total_slots,
    SUM(CASE WHEN ps.is_occupied = TRUE THEN 1 ELSE 0 END) AS occupied_slots,
    SUM(CASE WHEN ps.is_occupied = FALSE THEN 1 ELSE 0 END) AS available_slots,
    ROUND(
        100.0 * SUM(CASE WHEN ps.is_occupied = TRUE THEN 1 ELSE 0 END) / vt.capacity,
        2
    ) AS occupancy_pct
FROM vehicle_types vt
LEFT JOIN parking_slots ps ON vt.vehicle_type_id = ps.vehicle_type_id
GROUP BY vt.vehicle_type_id, vt.type_name, vt.capacity;

CREATE VIEW v_revenue_by_vehicle_type AS
SELECT
    vt.type_name AS vehicle_type,
    COUNT(pr.record_id) AS completed_sessions,
    COALESCE(SUM(pr.bill), 0) AS total_revenue,
    ROUND(COALESCE(AVG(pr.bill), 0), 2) AS avg_bill,
    ROUND(COALESCE(AVG(TIMESTAMPDIFF(MINUTE, pr.in_time, pr.out_time)), 0), 1) AS avg_stay_minutes
FROM vehicle_types vt
LEFT JOIN parking_records pr
    ON vt.vehicle_type_id = pr.vehicle_type_id
    AND pr.status = 'CHECKED_OUT'
GROUP BY vt.vehicle_type_id, vt.type_name;
