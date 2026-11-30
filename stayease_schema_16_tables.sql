-- StayEase: Smart PG & Hostel Management System  (16-table version)
-- MySQL 8.0.17+ / InnoDB / utf8mb4
--
-- Consolidation from the 26-table design (10 tables removed, no integrity lost):
--   tenant_profiles + roommate_preferences  -> columns on users            (1:1)
--   tenancies + security_deposits           -> columns on bookings         (1:1)
--   deposit_deductions                      -> JSON array on bookings      (always read with the deposit)
--   amenities + property_amenities          -> SET column on properties    (DB-enforced allowed values)
--   property_images                         -> JSON array on properties
--   complaint_images                        -> JSON array on complaints
--   food_poll_options                       -> JSON array on food_polls    (vote index validated in the app)

CREATE DATABASE IF NOT EXISTS stayease CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE stayease;

-- =====================================================
-- 1. USERS (account + tenant profile + roommate preferences)
-- =====================================================
CREATE TABLE users (
  id                       BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  full_name                VARCHAR(100) NOT NULL,
  email                    VARCHAR(150) NOT NULL UNIQUE,
  phone                    VARCHAR(15)  NOT NULL UNIQUE,
  password_hash            VARCHAR(255) NOT NULL,
  role                     ENUM('ADMIN','OWNER','MANAGER','TENANT') NOT NULL,
  gender                   ENUM('MALE','FEMALE','OTHER') NULL,
  is_active                BOOLEAN NOT NULL DEFAULT TRUE,

  -- tenant profile (NULL for non-tenants)
  date_of_birth            DATE NULL,
  occupation               VARCHAR(100) NULL,
  organization             VARCHAR(150) NULL,
  permanent_address        VARCHAR(255) NULL,
  emergency_contact_name   VARCHAR(100) NULL,
  emergency_contact_phone  VARCHAR(15)  NULL,
  emergency_relation       VARCHAR(50)  NULL,
  id_proof_type            ENUM('AADHAAR','PAN','PASSPORT','DRIVING_LICENSE','COLLEGE_ID') NULL,
  id_proof_url             VARCHAR(500) NULL,       -- keep in a PRIVATE bucket / signed URL

  -- roommate-matching preferences (NULL until the tenant fills them in)
  food_habit               ENUM('VEG','NON_VEG','EGGETARIAN','VEGAN') NULL,
  sleep_schedule           ENUM('EARLY_BIRD','NIGHT_OWL','FLEXIBLE') NULL,
  cleanliness              TINYINT UNSIGNED NULL,   -- 1 (relaxed) .. 5 (very tidy)
  smoking                  BOOLEAN NULL,
  budget_min               DECIMAL(10,2) NULL,
  budget_max               DECIMAL(10,2) NULL,

  created_at               TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at               TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  INDEX idx_users_role (role),
  -- a tenant account must always carry an emergency contact
  CONSTRAINT chk_tenant_emergency CHECK (
    role <> 'TENANT' OR (emergency_contact_name IS NOT NULL AND emergency_contact_phone IS NOT NULL)),
  CONSTRAINT chk_cleanliness CHECK (cleanliness IS NULL OR cleanliness BETWEEN 1 AND 5),
  CONSTRAINT chk_budget      CHECK (budget_min IS NULL OR budget_max IS NULL OR budget_min <= budget_max)
) ENGINE=InnoDB;

-- =====================================================
-- 2. DEVICE TOKENS  (Firebase Cloud Messaging; one user, many devices)
-- =====================================================
CREATE TABLE device_tokens (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT UNSIGNED NOT NULL,
  fcm_token   VARCHAR(255) NOT NULL UNIQUE,
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_dt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- =====================================================
-- 3. NOTIFICATIONS (in-app history)
-- =====================================================
CREATE TABLE notifications (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT UNSIGNED NOT NULL,
  title       VARCHAR(150) NOT NULL,
  body        VARCHAR(500) NOT NULL,
  type        VARCHAR(40) NULL,          -- RENT_DUE, BOOKING_UPDATE, COMPLAINT_UPDATE ...
  is_read     BOOLEAN NOT NULL DEFAULT FALSE,
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_n_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_n_user_read (user_id, is_read)
) ENGINE=InnoDB;

-- =====================================================
-- 4. PROPERTIES (amenities = SET, images = JSON)
-- =====================================================
CREATE TABLE properties (
  id                   BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  owner_id             BIGINT UNSIGNED NOT NULL,
  name                 VARCHAR(150) NOT NULL,
  description          TEXT NULL,
  address_line         VARCHAR(255) NOT NULL,
  locality             VARCHAR(100) NOT NULL,
  city                 VARCHAR(100) NOT NULL,
  state                VARCHAR(100) NOT NULL,
  pincode              VARCHAR(10)  NOT NULL,
  latitude             DECIMAL(9,6) NULL,
  longitude            DECIMAL(9,6) NULL,
  gender_type          ENUM('MALE','FEMALE','UNISEX') NOT NULL,
  food_provided        BOOLEAN NOT NULL DEFAULT FALSE,

  -- Only these values are accepted by the database. Adding a new amenity = ALTER TABLE.
  -- Filter with FIND_IN_SET('WIFI', amenities) or amenities & 1.
  amenities            SET('WIFI','LAUNDRY','PARKING','GYM','CCTV','POWER_BACKUP','AC',
                           'HOT_WATER','HOUSEKEEPING','TV','REFRIGERATOR','LIFT')
                       NOT NULL DEFAULT '',

  -- [{"url":"https://...","key":"provider-id"}, ...]  first item = cover photo
  images               JSON NOT NULL DEFAULT (JSON_ARRAY()),

  rent_due_day         TINYINT UNSIGNED NOT NULL DEFAULT 5,
  late_fee_grace_days  TINYINT UNSIGNED NOT NULL DEFAULT 3,
  late_fee_per_day     DECIMAL(8,2) NOT NULL DEFAULT 0,
  is_active            BOOLEAN NOT NULL DEFAULT TRUE,
  created_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

  CONSTRAINT fk_prop_owner FOREIGN KEY (owner_id) REFERENCES users(id),
  CONSTRAINT chk_due_day CHECK (rent_due_day BETWEEN 1 AND 28),
  INDEX idx_prop_search (city, locality, gender_type, is_active)
) ENGINE=InnoDB;

-- =====================================================
-- 5. PROPERTY MANAGERS (many-to-many)
-- =====================================================
CREATE TABLE property_managers (
  property_id  BIGINT UNSIGNED NOT NULL,
  manager_id   BIGINT UNSIGNED NOT NULL,
  PRIMARY KEY (property_id, manager_id),
  CONSTRAINT fk_pm_prop FOREIGN KEY (property_id) REFERENCES properties(id) ON DELETE CASCADE,
  CONSTRAINT fk_pm_user FOREIGN KEY (manager_id)  REFERENCES users(id)      ON DELETE CASCADE
) ENGINE=InnoDB;

-- =====================================================
-- 6. ROOMS
-- =====================================================
CREATE TABLE rooms (
  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  property_id       BIGINT UNSIGNED NOT NULL,
  room_number       VARCHAR(20) NOT NULL,
  floor_no          TINYINT NOT NULL DEFAULT 0,
  sharing_type      TINYINT UNSIGNED NOT NULL,        -- 1 = single, 2 = double, 3 = triple ...
  rent_per_bed      DECIMAL(10,2) NOT NULL,
  deposit_per_bed   DECIMAL(10,2) NOT NULL DEFAULT 0,
  has_ac            BOOLEAN NOT NULL DEFAULT FALSE,
  has_attached_bath BOOLEAN NOT NULL DEFAULT FALSE,
  UNIQUE KEY uq_room (property_id, room_number),
  CONSTRAINT fk_room_prop FOREIGN KEY (property_id) REFERENCES properties(id) ON DELETE CASCADE,
  CONSTRAINT chk_room_rent CHECK (rent_per_bed >= 0 AND deposit_per_bed >= 0)
) ENGINE=InnoDB;

-- =====================================================
-- 7. BEDS
-- =====================================================
CREATE TABLE beds (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  room_id     BIGINT UNSIGNED NOT NULL,
  bed_label   VARCHAR(10) NOT NULL,                   -- A, B, C ...
  status      ENUM('VACANT','RESERVED','OCCUPIED','MAINTENANCE') NOT NULL DEFAULT 'VACANT',
  UNIQUE KEY uq_bed (room_id, bed_label),
  CONSTRAINT fk_bed_room FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE,
  INDEX idx_bed_status (status)
) ENGINE=InnoDB;

-- =====================================================
-- 8. BOOKINGS (request -> approval -> stay -> security deposit, one row per booking)
-- =====================================================
CREATE TABLE bookings (
  id                       BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  tenant_id                BIGINT UNSIGNED NOT NULL,
  bed_id                   BIGINT UNSIGNED NOT NULL,
  status                   ENUM('PENDING','APPROVED','REJECTED','CANCELLED','CHECKED_IN','CHECKED_OUT')
                           NOT NULL DEFAULT 'PENDING',

  -- request / decision
  requested_move_in        DATE NOT NULL,
  tenant_note              VARCHAR(500) NULL,
  owner_remark             VARCHAR(500) NULL,
  decided_by               BIGINT UNSIGNED NULL,
  decided_at               TIMESTAMP NULL,

  -- the stay (was `tenancies`)
  start_date               DATE NULL,
  end_date                 DATE NULL,
  monthly_rent             DECIMAL(10,2) NOT NULL,   -- snapshot taken at booking time

  -- security deposit (was `security_deposits` + `deposit_deductions`)
  deposit_amount           DECIMAL(10,2) NOT NULL DEFAULT 0,
  deposit_status           ENUM('NONE','HELD','REFUND_PENDING','REFUNDED','FORFEITED') NOT NULL DEFAULT 'NONE',
  -- [{"reason":"Broken window","amount":500.00}, ...]
  deposit_deductions       JSON NOT NULL DEFAULT (JSON_ARRAY()),
  deposit_deduction_total  DECIMAL(10,2) NOT NULL DEFAULT 0,   -- app keeps = sum of the JSON amounts
  deposit_refundable       DECIMAL(10,2) GENERATED ALWAYS AS (deposit_amount - deposit_deduction_total) STORED,
  deposit_refunded_at      TIMESTAMP NULL,

  created_at               TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

  -- Non-NULL only while the booking holds the bed. The UNIQUE index makes
  -- double-booking impossible at database level (NULLs may repeat).
  active_bed_id            BIGINT UNSIGNED GENERATED ALWAYS AS
                             (CASE WHEN status IN ('APPROVED','CHECKED_IN') THEN bed_id ELSE NULL END) STORED,
  UNIQUE KEY uq_active_bed (active_bed_id),

  CONSTRAINT fk_bk_tenant  FOREIGN KEY (tenant_id)  REFERENCES users(id),
  CONSTRAINT fk_bk_bed     FOREIGN KEY (bed_id)     REFERENCES beds(id),
  CONSTRAINT fk_bk_decider FOREIGN KEY (decided_by) REFERENCES users(id),
  CONSTRAINT chk_bk_dates  CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
  CONSTRAINT chk_bk_rent   CHECK (monthly_rent >= 0),
  CONSTRAINT chk_bk_deduct CHECK (deposit_deduction_total >= 0 AND deposit_deduction_total <= deposit_amount),
  INDEX idx_bk_tenant (tenant_id, status),
  INDEX idx_bk_bed (bed_id, status)
) ENGINE=InnoDB;

-- =====================================================
-- 9. RENT DUES (one row per booking per month)
-- =====================================================
CREATE TABLE rent_dues (
  id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  booking_id     BIGINT UNSIGNED NOT NULL,
  billing_month  DATE NOT NULL,                       -- first day of the month
  amount_due     DECIMAL(10,2) NOT NULL,
  late_fee       DECIMAL(10,2) NOT NULL DEFAULT 0,    -- updated by a daily scheduled job
  due_date       DATE NOT NULL,
  status         ENUM('PENDING','PARTIAL','PAID','OVERDUE','WAIVED') NOT NULL DEFAULT 'PENDING',
  UNIQUE KEY uq_due (booking_id, billing_month),
  CONSTRAINT fk_rd_booking FOREIGN KEY (booking_id) REFERENCES bookings(id),
  CONSTRAINT chk_rd_amounts CHECK (amount_due >= 0 AND late_fee >= 0),
  INDEX idx_rd_status_due (status, due_date)
) ENGINE=InnoDB;

-- =====================================================
-- 10. PAYMENTS
-- =====================================================
CREATE TABLE payments (
  id               BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  booking_id       BIGINT UNSIGNED NOT NULL,
  rent_due_id      BIGINT UNSIGNED NULL,              -- NULL for deposit / other payments
  payment_type     ENUM('RENT','SECURITY_DEPOSIT','LATE_FEE','OTHER') NOT NULL DEFAULT 'RENT',
  amount           DECIMAL(10,2) NOT NULL,
  method           ENUM('CASH','UPI','CARD','BANK_TRANSFER') NOT NULL,
  transaction_ref  VARCHAR(100) NULL,
  receipt_number   VARCHAR(30) NOT NULL UNIQUE,
  paid_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  recorded_by      BIGINT UNSIGNED NULL,
  CONSTRAINT fk_pay_booking FOREIGN KEY (booking_id)  REFERENCES bookings(id),
  CONSTRAINT fk_pay_due     FOREIGN KEY (rent_due_id) REFERENCES rent_dues(id),
  CONSTRAINT fk_pay_user    FOREIGN KEY (recorded_by) REFERENCES users(id),
  CONSTRAINT chk_pay_amount CHECK (amount > 0),
  INDEX idx_pay_booking (booking_id, paid_at)
) ENGINE=InnoDB;

-- =====================================================
-- 11. COMPLAINTS (images = JSON)
-- =====================================================
CREATE TABLE complaints (
  id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  tenant_id     BIGINT UNSIGNED NOT NULL,
  property_id   BIGINT UNSIGNED NOT NULL,
  category      ENUM('ELECTRICAL','PLUMBING','CLEANING','FOOD','WIFI','SECURITY','OTHER') NOT NULL,
  title         VARCHAR(150) NOT NULL,
  description   TEXT NOT NULL,
  images        JSON NOT NULL DEFAULT (JSON_ARRAY()),   -- [{"url":"...","key":"..."}]
  priority      ENUM('LOW','MEDIUM','HIGH','URGENT') NOT NULL DEFAULT 'MEDIUM',
  status        ENUM('OPEN','ASSIGNED','IN_PROGRESS','RESOLVED','CLOSED') NOT NULL DEFAULT 'OPEN',
  assigned_to   BIGINT UNSIGNED NULL,
  resolve_by    DATETIME NULL,                          -- SLA deadline derived from priority
  resolved_at   DATETIME NULL,
  created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_c_tenant   FOREIGN KEY (tenant_id)   REFERENCES users(id),
  CONSTRAINT fk_c_property FOREIGN KEY (property_id) REFERENCES properties(id),
  CONSTRAINT fk_c_assignee FOREIGN KEY (assigned_to) REFERENCES users(id),
  INDEX idx_c_prop_status (property_id, status, priority)
) ENGINE=InnoDB;

-- =====================================================
-- 12. COMPLAINT UPDATES (status timeline; kept relational because it references users)
-- =====================================================
CREATE TABLE complaint_updates (
  id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  complaint_id  BIGINT UNSIGNED NOT NULL,
  updated_by    BIGINT UNSIGNED NOT NULL,
  new_status    ENUM('OPEN','ASSIGNED','IN_PROGRESS','RESOLVED','CLOSED') NOT NULL,
  comment       VARCHAR(500) NULL,
  created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_cu_c    FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE,
  CONSTRAINT fk_cu_user FOREIGN KEY (updated_by)   REFERENCES users(id)
) ENGINE=InnoDB;

-- =====================================================
-- 13. FOOD MENUS
-- =====================================================
CREATE TABLE food_menus (
  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  property_id  BIGINT UNSIGNED NOT NULL,
  menu_date    DATE NOT NULL,
  meal_type    ENUM('BREAKFAST','LUNCH','SNACKS','DINNER') NOT NULL,
  items        VARCHAR(500) NOT NULL,
  UNIQUE KEY uq_menu (property_id, menu_date, meal_type),
  CONSTRAINT fk_fm_prop FOREIGN KEY (property_id) REFERENCES properties(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- =====================================================
-- 14. FOOD RATINGS (one per tenant per menu)
-- =====================================================
CREATE TABLE food_ratings (
  id         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  menu_id    BIGINT UNSIGNED NOT NULL,
  tenant_id  BIGINT UNSIGNED NOT NULL,
  rating     TINYINT UNSIGNED NOT NULL,
  comment    VARCHAR(300) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_rating (menu_id, tenant_id),
  CONSTRAINT fk_fr_menu   FOREIGN KEY (menu_id)   REFERENCES food_menus(id) ON DELETE CASCADE,
  CONSTRAINT fk_fr_tenant FOREIGN KEY (tenant_id) REFERENCES users(id),
  CONSTRAINT chk_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB;

-- =====================================================
-- 15. FOOD POLLS (options = JSON array of strings)
-- =====================================================
CREATE TABLE food_polls (
  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  property_id  BIGINT UNSIGNED NOT NULL,
  week_start   DATE NOT NULL,
  question     VARCHAR(255) NOT NULL,
  options      JSON NOT NULL,                          -- ["Paneer","Chicken","Egg curry"]
  status       ENUM('OPEN','CLOSED') NOT NULL DEFAULT 'OPEN',
  CONSTRAINT fk_fp_prop FOREIGN KEY (property_id) REFERENCES properties(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- =====================================================
-- 16. FOOD POLL VOTES (one vote per tenant per poll)
-- =====================================================
CREATE TABLE food_poll_votes (
  id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  poll_id       BIGINT UNSIGNED NOT NULL,
  option_index  TINYINT UNSIGNED NOT NULL,             -- position in food_polls.options (0-based)
  tenant_id     BIGINT UNSIGNED NOT NULL,
  UNIQUE KEY uq_vote (poll_id, tenant_id),
  CONSTRAINT fk_fpv_poll   FOREIGN KEY (poll_id)   REFERENCES food_polls(id) ON DELETE CASCADE,
  CONSTRAINT fk_fpv_tenant FOREIGN KEY (tenant_id) REFERENCES users(id)
) ENGINE=InnoDB;

-- option_index must be a valid position in food_polls.options: validate this in the Spring Boot service
-- (reject index < 0 or >= number of options before inserting a vote).

-- =====================================================
-- ANALYTICS VIEWS (owner dashboard)
-- =====================================================
CREATE VIEW v_property_occupancy AS
SELECT p.id AS property_id, p.name,
       COUNT(b.id)                  AS total_beds,
       SUM(b.status = 'OCCUPIED')   AS occupied_beds,
       SUM(b.status = 'VACANT')     AS vacant_beds
FROM properties p
LEFT JOIN rooms r ON r.property_id = p.id
LEFT JOIN beds  b ON b.room_id = r.id
GROUP BY p.id, p.name;

CREATE VIEW v_monthly_rent_summary AS
SELECT r.property_id,
       rd.billing_month,
       SUM(rd.amount_due + rd.late_fee)                                            AS total_billed,
       SUM(CASE WHEN rd.status = 'PAID' THEN rd.amount_due + rd.late_fee ELSE 0 END) AS collected,
       SUM(CASE WHEN rd.status IN ('PENDING','PARTIAL','OVERDUE')
                THEN rd.amount_due + rd.late_fee ELSE 0 END)                       AS pending
FROM rent_dues rd
JOIN bookings bk ON bk.id = rd.booking_id
JOIN beds  b ON b.id = bk.bed_id
JOIN rooms r ON r.id = b.room_id
GROUP BY r.property_id, rd.billing_month;

CREATE VIEW v_complaint_stats AS
SELECT property_id, status, priority, COUNT(*) AS total
FROM complaints
GROUP BY property_id, status, priority;
