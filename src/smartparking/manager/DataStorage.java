package smartparking.manager;

import smartparking.model.ParkingRecord;
import smartparking.model.User;

import javax.swing.JOptionPane;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DataStorage {

    // =========================
    // XAMPP MYSQL CONFIGURATION
    // =========================

    private static final String DB_URL =
            "jdbc:mysql://localhost:3306/park_me"
                    + "?useSSL=false"
                    + "&allowPublicKeyRetrieval=true"
                    + "&serverTimezone=Asia/Dhaka";

    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "";

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");


    // =========================
    // STARTUP CONNECTION CHECK
    // =========================

    static {
        verifyDatabaseConnectionOnStartup();
    }

    private static void verifyDatabaseConnectionOnStartup() {
        try (Connection conn = getConnection()) {
            System.out.println("Connected to XAMPP MySQL database (park_me) successfully!");
            JOptionPane.showMessageDialog(
                    null,
                    "Connected to XAMPP MySQL database (park_me) successfully!",
                    "XAMPP MySQL Connected",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (SQLException e) {
            String hint = buildConnectionHint(e);
            System.err.println("XAMPP MySQL connection failed: " + e.getMessage());
            JOptionPane.showMessageDialog(
                    null,
                    "Unable to connect to XAMPP MySQL database (park_me).\n\n"
                            + hint + "\n\n"
                            + "Technical details: " + e.getMessage(),
                    "XAMPP MySQL Connection Required",
                    JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        }
    }

    private static String buildConnectionHint(SQLException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase();

        if (msg.contains("no suitable driver")) {
            return "MySQL Connector/J driver JAR is not added to your IntelliJ project dependencies.";
        }
        if (msg.contains("unknown database")) {
            return "Database 'park_me' was not found. Please import park_me_database.sql in phpMyAdmin.";
        }
        if (msg.contains("access denied")) {
            return "MySQL rejected the username or password. Check DB_USER and DB_PASSWORD in DataStorage.java.";
        }
        return "Please open XAMPP Control Panel, start MySQL (port 3306), and relaunch Park.Me.";
    }

    private static void showRuntimeDbError(String operation, Exception e) {
        System.err.println("MySQL error while " + operation + ": " + e.getMessage());
        JOptionPane.showMessageDialog(
                null,
                "Database error while " + operation + ".\n"
                        + "Please make sure XAMPP MySQL is still running.\n\n"
                        + "Details: " + e.getMessage(),
                "XAMPP MySQL Error",
                JOptionPane.ERROR_MESSAGE
        );
    }


    // =========================
    // DATABASE CONNECTION
    // =========================

    private static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    private static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    private static void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }


    // =========================
    // USER STORAGE
    // =========================

    public static void saveUsers(ArrayList<User> users) {
        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement deletePs = conn.prepareStatement(
                    "DELETE FROM users WHERE role = 'USER'")) {
                deletePs.executeUpdate();
            }

            try (PreparedStatement insertPs = conn.prepareStatement(
                    "INSERT INTO users (username, password, role) VALUES (?, ?, 'USER')")) {
                for (User user : users) {
                    insertPs.setString(1, user.getUsername());
                    insertPs.setString(2, user.getPassword());
                    insertPs.addBatch();
                }
                insertPs.executeBatch();
            }

            conn.commit();
        } catch (SQLException e) {
            rollbackQuietly(conn);
            showRuntimeDbError("saving users", e);
        } finally {
            closeQuietly(conn);
        }
    }

    public static ArrayList<User> loadUsers() {
        ArrayList<User> users = new ArrayList<>();
        String sql = "SELECT username, password FROM users WHERE role = 'USER' ORDER BY user_id ASC";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                users.add(new User(
                        rs.getString("username"),
                        rs.getString("password")
                ));
            }
        } catch (SQLException e) {
            showRuntimeDbError("loading users", e);
        }

        return users;
    }


    // =========================
    // ADMIN STORAGE
    // =========================

    public static void saveAdminCredentials(String username, String password) {
        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);

            Integer adminId = null;
            try (PreparedStatement findPs = conn.prepareStatement(
                    "SELECT user_id FROM users WHERE role = 'ADMIN' ORDER BY user_id ASC LIMIT 1");
                 ResultSet rs = findPs.executeQuery()) {
                if (rs.next()) {
                    adminId = rs.getInt("user_id");
                }
            }

            if (adminId != null) {
                try (PreparedStatement updatePs = conn.prepareStatement(
                        "UPDATE users SET username = ?, password = ? WHERE user_id = ?")) {
                    updatePs.setString(1, username);
                    updatePs.setString(2, password);
                    updatePs.setInt(3, adminId);
                    updatePs.executeUpdate();
                }
            } else {
                try (PreparedStatement insertPs = conn.prepareStatement(
                        "INSERT INTO users (username, password, role) VALUES (?, ?, 'ADMIN')")) {
                    insertPs.setString(1, username);
                    insertPs.setString(2, password);
                    insertPs.executeUpdate();
                }
            }

            conn.commit();
        } catch (SQLException e) {
            rollbackQuietly(conn);
            showRuntimeDbError("saving admin credentials", e);
        } finally {
            closeQuietly(conn);
        }
    }

    public static String[] loadAdminCredentials() {
        String sql = "SELECT username, password FROM users WHERE role = 'ADMIN' ORDER BY user_id ASC LIMIT 1";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return new String[]{
                        rs.getString("username"),
                        rs.getString("password")
                };
            }
        } catch (SQLException e) {
            showRuntimeDbError("loading admin credentials", e);
            System.exit(1);
        }

        // If the users table exists in MySQL but has no ADMIN row yet, initialize default admin in MySQL
        saveAdminCredentials("admin", "admin");
        return new String[]{"admin", "admin"};
    }


    // =========================
    // PARKING FEE STORAGE
    // =========================

    public static void saveFees(ArrayList<String> lines) {
        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);

            String updateSql = "UPDATE vehicle_types SET basic_fee = ?, fee_per_hour = ? WHERE type_name = ?";
            String insertSql = "INSERT INTO vehicle_types (type_name, slot_prefix, capacity, basic_fee, fee_per_hour) "
                    + "VALUES (?, ?, ?, ?, ?)";

            try (PreparedStatement updatePs = conn.prepareStatement(updateSql);
                 PreparedStatement insertPs = conn.prepareStatement(insertSql)) {

                for (String line : lines) {
                    String[] parts = line.split("\\|");
                    if (parts.length != 3) {
                        continue;
                    }

                    String typeName = parts[0];
                    int basicFee = Integer.parseInt(parts[1]);
                    int feePerHour = Integer.parseInt(parts[2]);

                    updatePs.setInt(1, basicFee);
                    updatePs.setInt(2, feePerHour);
                    updatePs.setString(3, typeName);
                    int updated = updatePs.executeUpdate();

                    if (updated == 0) {
                        insertPs.setString(1, typeName);
                        insertPs.setString(2, getDefaultPrefix(typeName));
                        insertPs.setInt(3, getDefaultCapacity(typeName));
                        insertPs.setInt(4, basicFee);
                        insertPs.setInt(5, feePerHour);
                        insertPs.executeUpdate();
                    }
                }
            }

            conn.commit();
        } catch (Exception e) {
            rollbackQuietly(conn);
            showRuntimeDbError("saving parking fees", e);
        } finally {
            closeQuietly(conn);
        }
    }

    public static ArrayList<String> loadFees() {
        ArrayList<String> lines = new ArrayList<>();
        String sql = "SELECT type_name, basic_fee, fee_per_hour FROM vehicle_types ORDER BY vehicle_type_id ASC";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lines.add(
                        rs.getString("type_name")
                                + "|" + rs.getInt("basic_fee")
                                + "|" + rs.getInt("fee_per_hour")
                );
            }
        } catch (SQLException e) {
            showRuntimeDbError("loading parking fees", e);
        }

        return lines;
    }


    // =========================
    // PARKING SLOT STORAGE
    // =========================

    private static class ParsedSlotCategory {
        String typeName;
        int capacity;
        Map<String, String> occupiedSlots = new LinkedHashMap<>();
    }

    public static void saveParkingSlots(ArrayList<String> lines) {
        List<ParsedSlotCategory> categories = new ArrayList<>();

        for (String line : lines) {
            String[] parts = line.split("\\|");
            if (parts.length < 2) {
                continue;
            }
            ParsedSlotCategory cat = new ParsedSlotCategory();
            cat.typeName = parts[0];
            cat.capacity = Integer.parseInt(parts[1]);

            for (int i = 2; i < parts.length; i++) {
                String[] kv = parts[i].split("=", 2);
                if (kv.length == 2 && !kv[1].isEmpty()) {
                    cat.occupiedSlots.put(kv[0], kv[1]);
                }
            }
            categories.add(cat);
        }

        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);

            // Clear all slot occupancy first so vehicle relocations or type changes
            // never hit the UNIQUE(current_vehicle_id) constraint mid-transaction.
            try (PreparedStatement clearPs = conn.prepareStatement(
                    "UPDATE parking_slots SET is_occupied = FALSE, current_vehicle_id = NULL")) {
                clearPs.executeUpdate();
            }

            // Synchronize capacities and physical slot rows per category
            for (ParsedSlotCategory cat : categories) {
                int vehicleTypeId = ensureVehicleType(conn, cat.typeName, cat.capacity);
                String prefix = getSlotPrefix(conn, vehicleTypeId, cat.typeName);

                try (PreparedStatement capPs = conn.prepareStatement(
                        "UPDATE vehicle_types SET capacity = ? WHERE vehicle_type_id = ?")) {
                    capPs.setInt(1, cat.capacity);
                    capPs.setInt(2, vehicleTypeId);
                    capPs.executeUpdate();
                }

                try (PreparedStatement delExtraPs = conn.prepareStatement(
                        "DELETE FROM parking_slots WHERE vehicle_type_id = ? AND slot_number > ?")) {
                    delExtraPs.setInt(1, vehicleTypeId);
                    delExtraPs.setInt(2, cat.capacity);
                    delExtraPs.executeUpdate();
                }

                try (PreparedStatement ensureSlotPs = conn.prepareStatement(
                        "INSERT IGNORE INTO parking_slots "
                                + "(slot_id, vehicle_type_id, slot_number, is_occupied, current_vehicle_id) "
                                + "VALUES (?, ?, ?, FALSE, NULL)")) {
                    for (int n = 1; n <= cat.capacity; n++) {
                        ensureSlotPs.setString(1, prefix + n);
                        ensureSlotPs.setInt(2, vehicleTypeId);
                        ensureSlotPs.setInt(3, n);
                        ensureSlotPs.addBatch();
                    }
                    ensureSlotPs.executeBatch();
                }
            }

            // Re-apply current occupancy with proper vehicle foreign keys
            try (PreparedStatement occupyPs = conn.prepareStatement(
                    "UPDATE parking_slots SET is_occupied = TRUE, current_vehicle_id = ? WHERE slot_id = ?")) {
                for (ParsedSlotCategory cat : categories) {
                    int vehicleTypeId = ensureVehicleType(conn, cat.typeName, cat.capacity);
                    for (Map.Entry<String, String> entry : cat.occupiedSlots.entrySet()) {
                        int vehicleId = ensureVehicle(conn, entry.getValue(), vehicleTypeId);
                        occupyPs.setInt(1, vehicleId);
                        occupyPs.setString(2, entry.getKey());
                        occupyPs.executeUpdate();
                    }
                }
            }

            conn.commit();
        } catch (Exception e) {
            rollbackQuietly(conn);
            showRuntimeDbError("saving parking slots", e);
        } finally {
            closeQuietly(conn);
        }
    }

    public static ArrayList<String> loadParkingSlots() {
        ArrayList<String> lines = new ArrayList<>();
        String typeSql = "SELECT vehicle_type_id, type_name, capacity FROM vehicle_types ORDER BY vehicle_type_id ASC";
        String occSql = "SELECT ps.slot_id, v.registration_no "
                + "FROM parking_slots ps "
                + "JOIN vehicles v ON ps.current_vehicle_id = v.vehicle_id "
                + "WHERE ps.vehicle_type_id = ? AND ps.is_occupied = TRUE "
                + "ORDER BY ps.slot_number ASC";

        try (Connection conn = getConnection();
             PreparedStatement typePs = conn.prepareStatement(typeSql);
             PreparedStatement occPs = conn.prepareStatement(occSql);
             ResultSet typeRs = typePs.executeQuery()) {

            while (typeRs.next()) {
                int typeId = typeRs.getInt("vehicle_type_id");
                String typeName = typeRs.getString("type_name");
                int capacity = typeRs.getInt("capacity");

                StringBuilder sb = new StringBuilder();
                sb.append(typeName).append("|").append(capacity);

                occPs.setInt(1, typeId);
                try (ResultSet occRs = occPs.executeQuery()) {
                    while (occRs.next()) {
                        sb.append("|")
                                .append(occRs.getString("slot_id"))
                                .append("=")
                                .append(occRs.getString("registration_no"));
                    }
                }

                lines.add(sb.toString());
            }
        } catch (SQLException e) {
            showRuntimeDbError("loading parking slots", e);
        }

        return lines;
    }


    // =========================
    // PARKING RECORD STORAGE
    // =========================

    public static void saveParkingRecords(ArrayList<ParkingRecord> records) {
        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement deletePs = conn.prepareStatement("DELETE FROM parking_records")) {
                deletePs.executeUpdate();
            }

            String insertSql = "INSERT INTO parking_records "
                    + "(vehicle_id, vehicle_type_id, slot_id, in_time, out_time, bill, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
                for (ParkingRecord record : records) {
                    int vehicleTypeId = ensureVehicleType(
                            conn,
                            record.getVehicleType(),
                            getDefaultCapacity(record.getVehicleType())
                    );
                    int vehicleId = ensureVehicle(conn, record.getRegistration(), vehicleTypeId);

                    LocalDateTime inLdt = LocalDateTime.parse(record.getInTime(), FORMATTER);
                    boolean isParked = "--".equals(record.getOutTime());

                    insertPs.setInt(1, vehicleId);
                    insertPs.setInt(2, vehicleTypeId);

                    String slotId = record.getAllocatedSlot();
                    if (slotId == null || "--".equals(slotId) || !slotExists(conn, slotId)) {
                        insertPs.setNull(3, Types.VARCHAR);
                    } else {
                        insertPs.setString(3, slotId);
                    }

                    insertPs.setTimestamp(4, Timestamp.valueOf(inLdt));

                    if (isParked) {
                        insertPs.setNull(5, Types.TIMESTAMP);
                        insertPs.setNull(6, Types.INTEGER);
                        insertPs.setString(7, "PARKED");
                    } else {
                        LocalDateTime outLdt = LocalDateTime.parse(record.getOutTime(), FORMATTER);
                        int billValue = Integer.parseInt(record.getBill());
                        insertPs.setTimestamp(5, Timestamp.valueOf(outLdt));
                        insertPs.setInt(6, billValue);
                        insertPs.setString(7, "CHECKED_OUT");
                    }

                    insertPs.executeUpdate();
                }
            }

            conn.commit();
        } catch (Exception e) {
            rollbackQuietly(conn);
            showRuntimeDbError("saving parking records", e);
        } finally {
            closeQuietly(conn);
        }
    }

    public static ArrayList<ParkingRecord> loadParkingRecords() {
        ArrayList<ParkingRecord> records = new ArrayList<>();
        String sql = "SELECT vt.type_name, v.registration_no, pr.in_time, pr.out_time, pr.slot_id, pr.bill "
                + "FROM parking_records pr "
                + "JOIN vehicles v ON pr.vehicle_id = v.vehicle_id "
                + "JOIN vehicle_types vt ON pr.vehicle_type_id = vt.vehicle_type_id "
                + "ORDER BY pr.record_id ASC";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String vehicleType = rs.getString("type_name");
                String registration = rs.getString("registration_no");

                Timestamp inTs = rs.getTimestamp("in_time");
                String inTime = inTs != null ? inTs.toLocalDateTime().format(FORMATTER) : "--";

                Timestamp outTs = rs.getTimestamp("out_time");
                String outTime = outTs != null ? outTs.toLocalDateTime().format(FORMATTER) : "--";

                String slotId = rs.getString("slot_id");
                String allocatedSlot = (slotId == null || slotId.isEmpty()) ? "--" : slotId;

                int billInt = rs.getInt("bill");
                String bill = rs.wasNull() ? "--" : String.valueOf(billInt);

                records.add(new ParkingRecord(
                        vehicleType,
                        registration,
                        inTime,
                        outTime,
                        allocatedSlot,
                        bill
                ));
            }
        } catch (SQLException e) {
            showRuntimeDbError("loading parking records", e);
        }

        return records;
    }


    // =========================
    // REGISTRATION LOOKUPS (MYSQL ONLY)
    // =========================

    public static ArrayList<String> loadAreas() {
        ArrayList<String> areas = new ArrayList<>();
        String sql = "SELECT area_name FROM registration_areas ORDER BY area_name ASC";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                areas.add(rs.getString("area_name"));
            }
        } catch (SQLException e) {
            showRuntimeDbError("loading registration areas", e);
        }

        return areas;
    }

    public static ArrayList<String> loadInitials() {
        ArrayList<String> initials = new ArrayList<>();
        String sql = "SELECT initial_code FROM registration_initials ORDER BY initial_code ASC";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                initials.add(rs.getString("initial_code"));
            }
        } catch (SQLException e) {
            showRuntimeDbError("loading registration initials", e);
        }

        return initials;
    }


    // =========================
    // INTERNAL RELATIONAL HELPERS
    // =========================

    private static int ensureVehicleType(Connection conn, String typeName, int defaultCap) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT vehicle_type_id FROM vehicle_types WHERE type_name = ?")) {
            ps.setString(1, typeName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("vehicle_type_id");
                }
            }
        }

        try (PreparedStatement insertPs = conn.prepareStatement(
                "INSERT INTO vehicle_types (type_name, slot_prefix, capacity, basic_fee, fee_per_hour) "
                        + "VALUES (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            insertPs.setString(1, typeName);
            insertPs.setString(2, getDefaultPrefix(typeName));
            insertPs.setInt(3, Math.max(1, defaultCap));
            insertPs.setInt(4, getDefaultBasicFee(typeName));
            insertPs.setInt(5, getDefaultHourlyFee(typeName));
            insertPs.executeUpdate();
            try (ResultSet keys = insertPs.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("Could not resolve vehicle type: " + typeName);
    }

    private static String getSlotPrefix(Connection conn, int vehicleTypeId, String typeName) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT slot_prefix FROM vehicle_types WHERE vehicle_type_id = ?")) {
            ps.setInt(1, vehicleTypeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("slot_prefix");
                }
            }
        }
        return getDefaultPrefix(typeName);
    }

    private static boolean slotExists(Connection conn, String slotId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM parking_slots WHERE slot_id = ?")) {
            ps.setString(1, slotId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static int ensureArea(Connection conn, String areaName) throws SQLException {
        try (PreparedStatement insertPs = conn.prepareStatement(
                "INSERT IGNORE INTO registration_areas (area_name) VALUES (?)")) {
            insertPs.setString(1, areaName);
            insertPs.executeUpdate();
        }
        try (PreparedStatement selectPs = conn.prepareStatement(
                "SELECT area_id FROM registration_areas WHERE area_name = ?")) {
            selectPs.setString(1, areaName);
            try (ResultSet rs = selectPs.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("area_id");
                }
            }
        }
        throw new SQLException("Could not resolve area: " + areaName);
    }

    private static int ensureInitial(Connection conn, String initialCode) throws SQLException {
        try (PreparedStatement insertPs = conn.prepareStatement(
                "INSERT IGNORE INTO registration_initials (initial_code) VALUES (?)")) {
            insertPs.setString(1, initialCode);
            insertPs.executeUpdate();
        }
        try (PreparedStatement selectPs = conn.prepareStatement(
                "SELECT initial_id FROM registration_initials WHERE initial_code = ?")) {
            selectPs.setString(1, initialCode);
            try (ResultSet rs = selectPs.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("initial_id");
                }
            }
        }
        throw new SQLException("Could not resolve initial: " + initialCode);
    }

    private static int ensureVehicle(Connection conn, String registration, int vehicleTypeId) throws SQLException {
        String normalized = registration.trim();

        // Parse "<AREA> <INITIAL> <6-DIGIT-NUMBER>" from the right
        String area = "UNKNOWN";
        String initial = "NA";
        String plateNumber = "000000";

        int lastSpace = normalized.lastIndexOf(' ');
        if (lastSpace > 0) {
            plateNumber = normalized.substring(lastSpace + 1).trim();
            int secondLastSpace = normalized.lastIndexOf(' ', lastSpace - 1);
            if (secondLastSpace > 0) {
                initial = normalized.substring(secondLastSpace + 1, lastSpace).trim();
                area = normalized.substring(0, secondLastSpace).trim();
            }
        }

        int areaId = ensureArea(conn, area);
        int initialId = ensureInitial(conn, initial);

        try (PreparedStatement findPs = conn.prepareStatement(
                "SELECT vehicle_id FROM vehicles "
                        + "WHERE registration_no = ? OR (area_id = ? AND initial_id = ? AND plate_number = ?) "
                        + "LIMIT 1")) {
            findPs.setString(1, normalized);
            findPs.setInt(2, areaId);
            findPs.setInt(3, initialId);
            findPs.setString(4, plateNumber);
            try (ResultSet rs = findPs.executeQuery()) {
                if (rs.next()) {
                    int vehicleId = rs.getInt("vehicle_id");
                    try (PreparedStatement updPs = conn.prepareStatement(
                            "UPDATE vehicles SET vehicle_type_id = ? WHERE vehicle_id = ?")) {
                        updPs.setInt(1, vehicleTypeId);
                        updPs.setInt(2, vehicleId);
                        updPs.executeUpdate();
                    }
                    return vehicleId;
                }
            }
        }

        try (PreparedStatement insertPs = conn.prepareStatement(
                "INSERT INTO vehicles (registration_no, area_id, initial_id, plate_number, vehicle_type_id) "
                        + "VALUES (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            insertPs.setString(1, normalized);
            insertPs.setInt(2, areaId);
            insertPs.setInt(3, initialId);
            insertPs.setString(4, plateNumber);
            insertPs.setInt(5, vehicleTypeId);
            insertPs.executeUpdate();

            try (ResultSet keys = insertPs.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("Could not insert vehicle: " + normalized);
    }

    private static String getDefaultPrefix(String typeName) {
        switch (typeName) {
            case "Car":   return "C";
            case "Truck": return "T";
            case "Bus":   return "BU";
            case "Bike":  return "B";
            default:      return "X";
        }
    }

    private static int getDefaultCapacity(String typeName) {
        switch (typeName) {
            case "Car":   return 20;
            case "Truck": return 35;
            case "Bus":   return 25;
            case "Bike":  return 10;
            default:      return 10;
        }
    }

    private static int getDefaultBasicFee(String typeName) {
        switch (typeName) {
            case "Car":   return 10;
            case "Truck": return 20;
            case "Bus":   return 25;
            case "Bike":  return 5;
            default:      return 10;
        }
    }

    private static int getDefaultHourlyFee(String typeName) {
        switch (typeName) {
            case "Car":   return 15;
            case "Truck": return 30;
            case "Bus":   return 20;
            case "Bike":  return 10;
            default:      return 15;
        }
    }
}
