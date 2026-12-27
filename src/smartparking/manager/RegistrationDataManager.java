package smartparking.manager;

import java.util.ArrayList;

public class RegistrationDataManager {

    // Load all area names directly from XAMPP MySQL
    public static ArrayList<String> getAreas() {
        return DataStorage.loadAreas();
    }

    // Load all initial options directly from XAMPP MySQL
    public static ArrayList<String> getInitials() {
        return DataStorage.loadInitials();
    }
}
