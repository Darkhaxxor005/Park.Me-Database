# Park.Me — Smart Parking Management System

**Park.Me** is a Java Swing desktop application backed by a **3NF relational MySQL/MariaDB database (XAMPP)** via **JDBC**. Originally developed as a university Java OOP & GUI project and upgraded with full relational database persistence, Park.Me manages role-based users, BRTA-style vehicle registration, automated slot allocation, real-time billing, record editing, and analytical SQL reporting.

---

## Table of Contents

1. [Features](#features)
2. [Tech Stack](#tech-stack)
3. [Project Structure](#project-structure)
4. [Database Design (3NF)](#database-design-3nf)
5. [Complete Setup Guide (Step-by-Step)](#complete-setup-guide-step-by-step)
   - [Step 1: Prerequisites](#step-1-prerequisites)
   - [Step 2: Start XAMPP & Import the Database](#step-2-start-xampp--import-the-database)
   - [Step 3: Configure Database Connection (Optional)](#step-3-configure-database-connection-optional)
   - [Step 4: Add MySQL Connector/J in IntelliJ IDEA](#step-4-add-mysql-connectorj-in-intellij-idea)
   - [Step 5: Run the Application](#step-5-run-the-application)
6. [Terminal Compilation & Execution](#terminal-compilation--execution)
7. [Default Accounts & Pricing](#default-accounts--pricing)
8. [Running Decision-Making SQL Queries](#running-decision-making-sql-queries)
9. [Application Flows & Business Rules](#application-flows--business-rules)
10. [Troubleshooting](#troubleshooting)
11. [Group Members & Contributions](#group-members--contributions)

---

## Features

### Authentication & Database Connectivity
- Strict **XAMPP MySQL startup verification**: displays a confirmation dialog when connected, or a clear diagnostic error dialog and exits if MySQL is stopped, the driver is missing, or the `park_me` database has not been imported.
- Mid-session disconnect alerts if XAMPP MySQL stops while the app is running.
- Role-based login (`ADMIN` and `USER`) with Enter-key support, separate menus, logout, and admin credential updates.

### User Management (Admin)
- Create, edit, and delete operator accounts directly in MySQL (`users` table).
- Prevents duplicate usernames and enforces password strength:
  - Minimum 6 characters
  - At least 1 uppercase letter, 1 lowercase letter, 1 number, and 1 special character

### Vehicle Entry
- Supports **Car**, **Truck**, **Bus**, and **Bike**.
- Builds BRTA-format registration numbers from database-backed dropdowns (`registration_areas` — 71 areas, `registration_initials` — 32 initials) plus a 6-digit plate number (e.g., `DHAKA METRO GA 123456`).
- Validates registration format, blocks duplicate active vehicles, allocates the first available slot, records entry timestamp, and displays an entry receipt.

### Vehicle Checkout & Billing
- Searches currently parked vehicles by registration number.
- Calculates parking duration and final bill using category-specific basic and hourly rates (with 30-minute rounding: `remainingMinutes >= 30` rounds up by 1 hour).
- Releases the occupied slot in `parking_slots`, marks the session `CHECKED_OUT` in `parking_records`, and provides a printable receipt.

### Parking Slot & Fee Management (Admin)
- View total, occupied, and available slots per vehicle category.
- Increase or reduce slot capacity (with safe vehicle relocation and protection against shrinking below active occupancy).
- Edit basic and hourly parking fees per category (`vehicle_types` table).

### Manage Data Table (Admin)
- Displays all active and historical parking sessions in a `JTable`.
- Exact registration search with cyclic repeat-match navigation, auto-scroll, and bold row highlighting.
- Inline record editing (`Update Selected`) with spinner-based date/time picker and strict checked-in vs. checked-out lock rules.
- `Clear Unparked` (removes only checked-out history) and `Clear All` (releases active slots before clearing all records).

---

## Tech Stack

- **Language:** Java (JDK 11+)
- **GUI Framework:** Java Swing (`JFrame`, `JPanel`, `JTable`, `JOptionPane`, etc.)
- **Database:** MySQL / MariaDB via **XAMPP**
- **Connectivity:** JDBC (`mysql-connector-j`)
- **Database Administration:** phpMyAdmin
- **IDE:** IntelliJ IDEA

---

## Project Structure

```text
Park.Me/
├── src/
│   └── smartparking/
│       ├── main/
│       │   └── Main.java
│       ├── model/
│       │   ├── User.java
│       │   ├── ParkingSlot.java
│       │   ├── ParkingFee.java
│       │   └── ParkingRecord.java
│       ├── manager/
│       │   ├── DataStorage.java             # JDBC MySQL persistence & connection checks
│       │   ├── RegistrationDataManager.java # Loads BRTA areas & initials from MySQL
│       │   ├── UserManager.java
│       │   ├── ParkingManager.java
│       │   ├── CashManager.java
│       │   ├── PasswordValidator.java
│       │   └── ParkingRecordManager.java
│       └── ui/
│           ├── LoginPanel.java
│           ├── AdminMainMenu.java
│           ├── UserMainMenu.java
│           ├── CreateUserPanel.java
│           ├── UserManagementPanel.java
│           ├── EditUserPanel.java
│           ├── ParkingSlotPanel.java
│           ├── CashValuePanel.java
│           ├── ChangeAdminCredentialsPanel.java
│           ├── RegistrationPanel.java
│           ├── EntryPanel.java
│           ├── OutPanel.java
│           ├── ManageDataTablePanel.java
│           └── UpdateParkingRecordPanel.java
├── database/
│   ├── park_me_database.sql                 # 3NF schema, constraints, seed data & views
│   └── decision_making_queries.sql          # 10 analytical SQL queries for reporting
├── lib/
│   └── mysql-connector-j-*.jar              # MySQL JDBC Driver
├── .gitignore
└── README.md
```

> **Note:** Local `.txt` file storage (`data/`) has been completely removed. All application data is stored exclusively in the `park_me` MySQL database.

---

## Database Design (3NF)

The database (`park_me`) is normalized to **Third Normal Form (3NF)** with primary keys, foreign keys, `UNIQUE` constraints, `CHECK` constraints, and indexes.

### Tables (7)

| Table | Purpose |
| :--- | :--- |
| `users` | Stores `ADMIN` and `USER` (operator) accounts with unique usernames. |
| `vehicle_types` | Master table for vehicle categories (`Car`, `Truck`, `Bus`, `Bike`), slot prefixes, capacities, basic fees, and hourly fees. |
| `registration_areas` | Normalized lookup table containing all 71 BRTA district/metro areas. |
| `registration_initials` | Normalized lookup table containing all 32 BRTA vehicle series initials. |
| `vehicles` | Unique vehicle registry linking `area_id`, `initial_id`, 6-digit `plate_number`, and `vehicle_type_id`. |
| `parking_slots` | Physical slot inventory (90 default slots: `C1–C20`, `T1–T35`, `BU1–BU25`, `B1–B10`) tracking live occupancy and `current_vehicle_id`. |
| `parking_records` | Transaction history storing `in_time`, `out_time`, `slot_id`, `bill`, and `status` (`PARKED` / `CHECKED_OUT`). |

### Reporting Views (3)

| View | Purpose |
| :--- | :--- |
| `v_active_parking` | Lists all currently parked vehicles with slot, category, entry time, and elapsed minutes. |
| `v_slot_utilization` | Shows live total, occupied, available slots, and occupancy percentage per vehicle category. |
| `v_revenue_by_vehicle_type` | Aggregates total checkouts, revenue, average bill, and average stay per vehicle category. |

---

## Complete Setup Guide (Step-by-Step)

### Step 1: Prerequisites

Install the following before running the project:
1. **Java JDK 11 or higher** (e.g., OpenJDK 17 / 21)
2. **IntelliJ IDEA** (Community or Ultimate Edition)
3. **XAMPP** (for Apache + MySQL/MariaDB + phpMyAdmin) — [apachefriends.org](https://www.apachefriends.org/)
4. **MySQL Connector/J (Platform Independent ZIP/JAR)** — [dev.mysql.com/downloads/connector/j](https://dev.mysql.com/downloads/connector/j/)

---

### Step 2: Start XAMPP & Import the Database

1. Open **XAMPP Control Panel** and click **Start** on both **Apache** and **MySQL** (ensure MySQL runs on default port `3306`).
2. Open your browser and go to:
   ```text
   http://localhost/phpmyadmin
   ```
3. Click the **Import** tab in the top navigation bar.
4. Click **Choose File** and select `database/park_me_database.sql`.
5. Scroll to the bottom and click **Import** (or **Go**).
6. Verify that the **`park_me`** database appears in the left sidebar with **7 tables**, **3 views**, 71 BRTA areas, 32 initials, 90 parking slots, and preloaded sample records.

---

### Step 3: Configure Database Connection (Optional)

`src/smartparking/manager/DataStorage.java` is preconfigured for default XAMPP installations:

```java
private static final String DB_URL =
        "jdbc:mysql://localhost:3306/park_me"
                + "?useSSL=false"
                + "&allowPublicKeyRetrieval=true"
                + "&serverTimezone=Asia/Dhaka";

private static final String DB_USER = "root";
private static final String DB_PASSWORD = "";
```

If your MySQL server uses a different port (e.g., `3307`) or has a password set for `root`, update `DB_URL`, `DB_USER`, and `DB_PASSWORD` accordingly.

---

### Step 4: Add MySQL Connector/J in IntelliJ IDEA

1. Download **MySQL Connector/J** (select **Platform Independent** -> **ZIP Archive**), extract it, and copy `mysql-connector-j-*.jar` into the `lib/` folder inside your `Park.Me` project.
2. Open the `Park.Me` project in **IntelliJ IDEA**.
3. Go to **File -> Project Structure** (`Ctrl + Alt + Shift + S`).
4. Select **Modules** -> choose your project module -> open the **Dependencies** tab.
5. Click **`+` -> JARs or Directories...** and select `lib/mysql-connector-j-*.jar`.
6. Ensure its checkbox is ticked, then click **Apply -> OK**.

---

### Step 5: Run the Application

1. Confirm **MySQL** is running in XAMPP.
2. Open `src/smartparking/main/Main.java`.
3. Right-click inside the editor and select **Run 'Main.main()'**.
4. A popup stating **"Connected to XAMPP MySQL database (park_me) successfully!"** will appear, followed by the **Park.Me Login** window.

---

## Terminal Compilation & Execution

To compile and run from a terminal (replace `mysql-connector-j-8.4.0.jar` with your exact JAR filename):

**Windows (PowerShell / CMD):**
```bash
mkdir out
dir /s /B src\*.java > sources.txt
javac -d out @sources.txt
java -cp "out;lib/mysql-connector-j-8.4.0.jar" smartparking.main.Main
```

**macOS / Linux / Git Bash:**
```bash
mkdir -p out
javac -d out $(find src -name "*.java")
java -cp "out:lib/mysql-connector-j-8.4.0.jar" smartparking.main.Main
```

---

## Default Accounts & Pricing

### Default Accounts (Seeded in `users`)

| Role | Username | Password |
| :--- | :--- | :--- |
| **Admin** | `admin` | `admin` |
| **Operator (User)** | `operator1` | `Pass@123` |
| **Operator (User)** | `operator2` | `Park@456` |

### Default Capacities & Fees (Seeded in `vehicle_types`)

| Vehicle Type | Slot Prefix | Default Capacity | Basic Fee | Fee / Hour |
| :--- | :--- | :---: | :---: | :---: |
| **Car** | `C` (`C1–C20`) | 20 | 10 | 15 |
| **Truck** | `T` (`T1–T35`) | 35 | 20 | 30 |
| **Bus** | `BU` (`BU1–BU25`) | 25 | 25 | 20 |
| **Bike** | `B` (`B1–B10`) | 10 | 5 | 10 |

---

## Running Decision-Making SQL Queries

`database/decision_making_queries.sql` contains **10 analytical SQL queries** designed for business intelligence and project demonstrations:

1. **Q1:** Revenue & average stay analysis by vehicle type (`LEFT JOIN`, `GROUP BY`, `TIMESTAMPDIFF`)
2. **Q2:** Real-time slot capacity & utilization status (`v_slot_utilization`, `CASE WHEN`)
3. **Q3:** Peak entry hours analysis (`HOUR()`, `COUNT(DISTINCT)`)
4. **Q4:** Daily revenue & weekday/weekend traffic trend (`DATE()`, `DAYNAME()`)
5. **Q5:** Frequent / repeat customers for loyalty passes (4-table `JOIN`, `HAVING`)
6. **Q6:** Traffic & revenue breakdown by BRTA registration area
7. **Q7:** Revenue yield per allocated slot per category
8. **Q8:** Live estimated receivable bill for currently parked vehicles (`v_active_parking`)
9. **Q9:** Above-average stay duration sessions (scalar subquery)
10. **Q10:** Zero-activity vehicle category audit

**How to run them:** Open `http://localhost/phpmyadmin` -> select **`park_me`** -> open the **SQL** tab -> paste any query from `database/decision_making_queries.sql` -> click **Go**.

---

## Application Flows & Business Rules

### Admin Menu Flow
```text
Login (Admin) -> Admin Main Menu
                 ├── Create New User
                 ├── Delete / Edit User
                 ├── Manage Data Table (Search / Update / Clear)
                 ├── Manage Parking Slot (Capacity & Relocation)
                 ├── Edit Cash Values (Basic & Hourly Fees)
                 ├── Change Admin Credentials
                 └── Logout
```

### User (Operator) Menu Flow
```text
Login (User)  -> User Main Menu
                 ├── Vehicle Entry (Validate -> Allocate Slot -> Save -> Receipt)
                 ├── Vehicle Out   (Search -> Calculate Bill -> Free Slot -> Receipt)
                 └── Logout
```

### Record Update Lock Rules

| Record State | Editable Fields | Locked Fields |
| :--- | :--- | :--- |
| **Checked-In (`Out Time = --`)** | Vehicle Type, Registration, In Time, Allocated Slot | Out Time, Bill |
| **Checked-Out (`Out Time != --`)** | Vehicle Type, Registration, In Time, Out Time, Bill | Allocated Slot |

---

## Troubleshooting

| Error Message | Cause & Fix |
| :--- | :--- |
| **No suitable driver found** | `mysql-connector-j-*.jar` is not attached to your IntelliJ module dependencies (see [Step 4](#step-4-add-mysql-connectorj-in-intellij-idea)). |
| **Communications link failure** | XAMPP MySQL is not running or is using a port other than `3306`. Start MySQL in XAMPP Control Panel. |
| **Unknown database 'park_me'** | You haven't imported `database/park_me_database.sql` in phpMyAdmin yet (see [Step 2](#step-2-start-xampp--import-the-database)). |
| **Access denied for user 'root'** | Your local MySQL has a non-empty password. Update `DB_PASSWORD` in `DataStorage.java`. |

---

## Group Members & Contributions

**Team Name:** Anubis

| Name | Student ID | Contribution |
| :--- | :--- | :--- |
| **Indra Das** | 2024100000549 | Core system development, overall architecture, authentication, user management, entry/checkout logic, database & storage integration, Manage Data Table, record update functionality, and validation. |
| **Shah Alam Khan Saad** | 2024100000539 | Parking slot management, vehicle-type slot allocation, capacity management, occupied/available slot handling, capacity reduction and vehicle relocation. |
| **Sabrina Tabassum** | 2025000000292 | Parking fee/cash management, admin menu features, fee validation, and administrative system configuration. |
| **Sanjida Hossain Anny** | 2024100000555 | Vehicle registration handling, area and initial selection, registration validation, and supporting Swing UI components/layouts. |
| **Md Sefat Ullah** | 2024100000558 | Supporting Swing UI components, input/output screens, testing, bug checking, and documentation support. |
