import java.io.FileInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Properties;
import java.util.Scanner;

// Reads all keyboard input in one place, so bad input never crashes the program
class Input {
    private final Scanner sc = new Scanner(System.in);

    String text(String prompt) {
        System.out.print(prompt);
        if (!sc.hasNextLine()) {          // input was closed (Ctrl+D / Ctrl+Z)
            System.out.println("\nInput closed. Exiting.");
            System.exit(0);
        }
        return sc.nextLine().trim();
    }

    // keeps asking until the user types a whole number from min to max
    int number(String prompt, int min, int max) {
        while (true) {
            String s = text(prompt);
            try {
                int n = Integer.parseInt(s);
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException e) {
                // not a number: fall through to the message below
            }
            System.out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }
}

// Prices and capacity come from fees.properties, not from the code
class FeeRules {
    final int slots;
    final int unitMinutes;
    private final BigDecimal carRate, bikeRate, carCap, bikeCap;

    FeeRules(String file) throws IOException {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            p.load(in);
        }
        slots = whole(p, "slots");
        unitMinutes = whole(p, "unit.minutes");
        carRate = money(p, "car.rate");
        bikeRate = money(p, "bike.rate");
        carCap = money(p, "car.cap");
        bikeCap = money(p, "bike.cap");
    }

    private static String value(Properties p, String key) {
        String v = p.getProperty(key);
        if (v == null) throw new IllegalArgumentException("Missing setting: " + key);
        return v.trim();
    }

    private static int whole(Properties p, String key) {
        int n = Integer.parseInt(value(p, key));
        if (n <= 0) throw new IllegalArgumentException(key + " must be more than 0");
        return n;
    }

    private static BigDecimal money(Properties p, String key) {
        BigDecimal n = new BigDecimal(value(p, key));
        if (n.signum() < 0) throw new IllegalArgumentException(key + " cannot be negative");
        return n;
    }

    // every started block is charged, and there is at least one block
    BigDecimal fee(VehicleType type, Duration stay) {
        long blockSeconds = unitMinutes * 60L;
        long blocks = Math.max(1, (stay.getSeconds() + blockSeconds - 1) / blockSeconds);
        BigDecimal rate = (type == VehicleType.CAR) ? carRate : bikeRate;
        BigDecimal cap = (type == VehicleType.CAR) ? carCap : bikeCap;
        BigDecimal amount = rate
                .multiply(BigDecimal.valueOf(blocks * unitMinutes))
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        if (cap.signum() > 0) amount = amount.min(cap);
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}

enum VehicleType { CAR, BIKE }

class Vehicle {
    final String plate;
    final VehicleType type;
    final int slot;
    final Instant inTime = Instant.now();

    Vehicle(String plate, VehicleType type, int slot) {
        this.plate = plate;
        this.type = type;
        this.slot = slot;
    }
}

class SystemApp {
    private static final DateTimeFormatter TIME = DateTimeFormatter
            .ofPattern("dd-MM-yyyy HH:mm:ss")
            .withZone(ZoneId.of("Asia/Kolkata"));

    private final Input in;
    private final FeeRules rules;
    private final ArrayList<String> users = new ArrayList<>();
    private final ArrayList<String> passwords = new ArrayList<>();
    private final Vehicle[] slots;

    SystemApp(Input in, FeeRules rules) {
        this.in = in;
        this.rules = rules;
        this.slots = new Vehicle[rules.slots];
    }

    // ---------------- ADMIN ----------------
    void register() {
        String u = in.text("Enter username: ");
        String p = in.text("Enter password: ");
        if (u.isEmpty() || p.isEmpty()) {
            System.out.println("Username and password cannot be empty.");
        } else if (users.contains(u)) {
            System.out.println("That username already exists.");
        } else {
            users.add(u);
            passwords.add(p);
            System.out.println("Admin registered.");
        }
    }

    void login() {
        String u = in.text("Enter username: ");
        String p = in.text("Enter password: ");
        int i = users.indexOf(u);
        if (i == -1 || !passwords.get(i).equals(p)) {
            System.out.println("Wrong username or password.");
            return;
        }
        System.out.println("Login successful.");
        parkingMenu();
    }

    private void parkingMenu() {
        int choice;
        do {
            System.out.println("\n----- Menu -----");
            System.out.println("1. Park Vehicle");
            System.out.println("2. Unpark Vehicle (Bill)");
            System.out.println("3. View Status");
            System.out.println("4. Search Vehicle");
            System.out.println("5. Logout");
            choice = in.number("Enter choice: ", 1, 5);
            switch (choice) {
                case 1 -> park();
                case 2 -> unpark();
                case 3 -> view();
                case 4 -> search();
                default -> System.out.println("Logged out.");
            }
        } while (choice != 5);
    }

    // ---------------- HELPERS ----------------
    // "mh 12-ab 1234" becomes "MH12AB1234"
    private static String clean(String plate) {
        return plate.toUpperCase().replaceAll("[\\s-]", "");
    }

    private static boolean isValidPlate(String plate) {
        return plate.matches("[A-Z]{2}[0-9]{1,2}[A-Z]{0,3}[0-9]{4}")   // MH12AB1234
            || plate.matches("[0-9]{2}BH[0-9]{4}[A-Z]{1,2}");          // 22BH1234AA
    }

    private Vehicle find(String plate) {
        for (Vehicle v : slots) {
            if (v != null && v.plate.equals(plate)) return v;
        }
        return null;
    }

    private int firstFreeSlot() {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) return i;
        }
        return -1;
    }

    // ---------------- PARK ----------------
    private void park() {
        int free = firstFreeSlot();
        if (free == -1) {
            System.out.println("Parking full.");
            return;
        }
        String plate = clean(in.text("Enter plate (e.g. MH12AB1234, blank to cancel): "));
        if (plate.isEmpty()) return;
        if (!isValidPlate(plate)) {
            System.out.println("Invalid number plate.");
            return;
        }
        if (find(plate) != null) {
            System.out.println("This vehicle is already parked.");
            return;
        }
        int t = in.number("Enter 1 for Car or 2 for Bike: ", 1, 2);
        VehicleType type = (t == 1) ? VehicleType.CAR : VehicleType.BIKE;
        slots[free] = new Vehicle(plate, type, free + 1);
        System.out.println("Vehicle parked at slot " + (free + 1));
    }

    // ---------------- UNPARK ----------------
    private void unpark() {
        Vehicle v = find(clean(in.text("Enter plate number: ")));
        if (v == null) {
            System.out.println("Vehicle not found.");
            return;
        }
        Instant outTime = Instant.now();                 // read the clock only once
        Duration stay = Duration.between(v.inTime, outTime);
        BigDecimal amount = rules.fee(v.type, stay);

        System.out.println("Amount due: Rs. " + amount);
        int pay = in.number("Payment 1 Cash, 2 UPI, 3 Card, 0 Cancel: ", 0, 3);
        if (pay == 0) {
            System.out.println("Cancelled. Vehicle is still parked.");
            return;
        }
        String mode = new String[] {"Cash", "UPI", "Card"}[pay - 1];

        System.out.println("\n========== PARKING RECEIPT ==========");
        System.out.println("Plate No     : " + v.plate);
        System.out.println("Vehicle Type : " + v.type);
        System.out.println("Slot No      : " + v.slot);
        System.out.println("In Time      : " + TIME.format(v.inTime));
        System.out.println("Out Time     : " + TIME.format(outTime));
        System.out.println("Duration     : " + text(stay));
        System.out.println("Amount Paid  : Rs. " + amount + " (" + mode + ")");
        System.out.println("=====================================");
        slots[v.slot - 1] = null;
    }

    private static String text(Duration d) {
        return d.toHours() + " h " + d.toMinutesPart() + " min " + d.toSecondsPart() + " s";
    }

    // ---------------- VIEW AND SEARCH ----------------
    private void view() {
        for (int i = 0; i < slots.length; i++) {
            Vehicle v = slots[i];
            String status = (v == null) ? "Empty" : v.type + "  " + v.plate;
            System.out.println("[" + (i + 1) + "] " + status);
        }
    }

    private void search() {
        Vehicle v = find(clean(in.text("Enter plate number: ")));
        if (v == null) {
            System.out.println("Vehicle not found.");
            return;
        }
        System.out.println("Slot     : " + v.slot);
        System.out.println("Type     : " + v.type);
        System.out.println("In Time  : " + TIME.format(v.inTime));
        System.out.println("Duration : " + text(Duration.between(v.inTime, Instant.now())));
    }
}

public class Main {
    public static void main(String[] args) {
        FeeRules rules;
        try {
            rules = new FeeRules("fees.properties");
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("Could not read fees.properties: " + e.getMessage());
            return;
        }
        Input in = new Input();
        SystemApp app = new SystemApp(in, rules);
        int choice;
        do {
            System.out.println("\n------ Parking Management System ------");
            System.out.println("1. Register Admin");
            System.out.println("2. Login");
            System.out.println("3. Exit");
            choice = in.number("Enter choice: ", 1, 3);
            switch (choice) {
                case 1 -> app.register();
                case 2 -> app.login();
                default -> System.out.println("Exiting...");
            }
        } while (choice != 3);
    }
}