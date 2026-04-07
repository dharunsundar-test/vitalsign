import java.util.*;
import java.io.*;
import java.text.SimpleDateFormat;

// ============================================================
//  VitalSign — Terminal-Based Medical Triage & Hospital System
//  Author  : Your Name
//  Course  : Java Programming
//  Desc    : OOP simulation of an ER using Abstract classes,
//            Interfaces, Enums, PriorityQueue, HashMap, and
//            a custom Comparator with CLI animations.
// ============================================================


// ─────────────────────────────────────────────
//  ENUMS
// ─────────────────────────────────────────────

enum TriageLevel {
    EMERGENT(1), URGENT(2), STABLE(3);

    private final int priority;
    TriageLevel(int p) { this.priority = p; }
    public int getPriority() { return priority; }
}

enum Specialty {
    CARDIOLOGY, TRAUMA, NEUROLOGY, GENERAL
}

enum RoomStatus {
    VACANT, OCCUPIED
}


// ─────────────────────────────────────────────
//  INTERFACE : Treatment
// ─────────────────────────────────────────────

interface Treatment {
    void apply(Patient patient);
    String getName();
}


// ─────────────────────────────────────────────
//  TREATMENT IMPLEMENTATIONS
// ─────────────────────────────────────────────

class Medication implements Treatment {
    @Override
    public void apply(Patient p) {
        int gain = 20;
        p.setHealthScore(Math.min(100, p.getHealthScore() + gain));
        System.out.println(ANSI.GREEN + "  [✔] Medication administered. Health +" + gain + ANSI.RESET);
    }
    @Override public String getName() { return "Medication"; }
}

class Surgery implements Treatment {
    @Override
    public void apply(Patient p) {
        Random rng = new Random();
        if (rng.nextBoolean()) {
            int gain = 40;
            p.setHealthScore(Math.min(100, p.getHealthScore() + gain));
            System.out.println(ANSI.GREEN + "  [✔] Surgery successful! Health +" + gain + ANSI.RESET);
        } else {
            int loss = 10;
            p.setHealthScore(Math.max(0, p.getHealthScore() - loss));
            System.out.println(ANSI.RED + "  [✘] Surgery had complications. Health -" + loss + ANSI.RESET);
        }
    }
    @Override public String getName() { return "Surgery"; }
}

class Observation implements Treatment {
    @Override
    public void apply(Patient p) {
        int gain = 5;
        p.setHealthScore(Math.min(100, p.getHealthScore() + gain));
        System.out.println(ANSI.YELLOW + "  [~] Patient observed. Health +" + gain + ANSI.RESET);
    }
    @Override public String getName() { return "Observation"; }
}


// ─────────────────────────────────────────────
//  SYMPTOM CLASS
// ─────────────────────────────────────────────

class Symptom {
    private String name;
    private Specialty requiredSpecialty;
    private TriageLevel severity;

    public Symptom(String name, Specialty specialty, TriageLevel severity) {
        this.name = name;
        this.requiredSpecialty = specialty;
        this.severity = severity;
    }

    public String getName()                  { return name; }
    public Specialty getRequiredSpecialty()  { return requiredSpecialty; }
    public TriageLevel getSeverity()         { return severity; }

    @Override
    public String toString() {
        return name + " [" + requiredSpecialty + " / " + severity + "]";
    }
}


// ─────────────────────────────────────────────
//  ABSTRACT CLASS : Person
// ─────────────────────────────────────────────

abstract class Person {
    private static int idCounter = 1000;
    protected int id;
    protected String name;
    protected int age;

    public Person(String name, int age) {
        this.id   = idCounter++;
        this.name = name;
        this.age  = age;
    }

    public int    getId()   { return id; }
    public String getName() { return name; }
    public int    getAge()  { return age; }

    public abstract String getRole();
}


// ─────────────────────────────────────────────
//  PATIENT CLASS
// ─────────────────────────────────────────────

class Patient extends Person {
    private int healthScore;
    private TriageLevel triageLevel;
    private List<Symptom> symptoms;
    private Doctor assignedDoctor;
    private Room   assignedRoom;
    private long   timeAdmitted;
    private boolean discharged;

    public Patient(String name, int age, List<Symptom> symptoms) {
        super(name, age);
        this.symptoms     = symptoms;
        this.healthScore  = 60 + new Random().nextInt(21); // 60–80 at admission
        this.triageLevel  = autoAssignTriage();
        this.timeAdmitted = System.currentTimeMillis();
        this.discharged   = false;
    }

    // Auto-assigns triage based on the most severe symptom
    private TriageLevel autoAssignTriage() {
        TriageLevel worst = TriageLevel.STABLE;
        for (Symptom s : symptoms) {
            if (s.getSeverity().getPriority() < worst.getPriority()) {
                worst = s.getSeverity();
            }
        }
        return worst;
    }

    // Returns the specialty required by the most critical symptom
    public Specialty getRequiredSpecialty() {
        for (Symptom s : symptoms) {
            if (s.getSeverity() == triageLevel) return s.getRequiredSpecialty();
        }
        return Specialty.GENERAL;
    }

    // Time-decay: called on every menu action
    public void applyTimeDecay() {
        if (!discharged) {
            int decay = new Random().nextInt(4) + 2; // 2–5 hp loss
            healthScore = Math.max(0, healthScore - decay);
        }
    }

    // Getters & Setters
    public int         getHealthScore()             { return healthScore; }
    public void        setHealthScore(int h)         { this.healthScore = h; }
    public TriageLevel getTriageLevel()             { return triageLevel; }
    public List<Symptom> getSymptoms()              { return symptoms; }
    public Doctor      getAssignedDoctor()          { return assignedDoctor; }
    public void        setAssignedDoctor(Doctor d)  { this.assignedDoctor = d; }
    public Room        getAssignedRoom()            { return assignedRoom; }
    public void        setAssignedRoom(Room r)      { this.assignedRoom = r; }
    public long        getTimeAdmitted()            { return timeAdmitted; }
    public boolean     isDischarged()               { return discharged; }
    public void        setDischarged(boolean b)     { this.discharged = b; }

    @Override public String getRole() { return "Patient"; }

    public String getHealthBar() {
        int filled = healthScore / 10;
        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < 10; i++) bar.append(i < filled ? "█" : "░");
        bar.append("] ").append(healthScore).append("%");
        return bar.toString();
    }

    public String getTriageTag() {
        switch (triageLevel) {
            case EMERGENT: return ANSI.RED    + "[EMERGENT]" + ANSI.RESET;
            case URGENT:   return ANSI.YELLOW + "[URGENT]"   + ANSI.RESET;
            case STABLE:   return ANSI.GREEN  + "[STABLE]"   + ANSI.RESET;
            default:       return "[UNKNOWN]";
        }
    }
}


// ─────────────────────────────────────────────
//  DOCTOR CLASS
// ─────────────────────────────────────────────

class Doctor extends Person {
    private Specialty specialty;
    private boolean   available;
    private Patient   currentPatient;

    public Doctor(String name, int age, Specialty specialty) {
        super(name, age);
        this.specialty     = specialty;
        this.available     = true;
        this.currentPatient = null;
    }

    public Specialty getSpecialty()                    { return specialty; }
    public boolean   isAvailable()                     { return available; }
    public void      setAvailable(boolean a)           { this.available = a; }
    public Patient   getCurrentPatient()               { return currentPatient; }
    public void      setCurrentPatient(Patient p)      { this.currentPatient = p; }

    @Override public String getRole() { return "Doctor"; }

    @Override
    public String toString() {
        String status = available ? ANSI.GREEN + "Available" + ANSI.RESET
                                  : ANSI.RED   + "Busy"      + ANSI.RESET;
        return String.format("Dr. %-15s | %-12s | %s", name, specialty, status);
    }
}


// ─────────────────────────────────────────────
//  ROOM CLASS
// ─────────────────────────────────────────────

class Room {
    private int        roomNumber;
    private RoomStatus status;
    private Patient    occupant;

    public Room(int number) {
        this.roomNumber = number;
        this.status     = RoomStatus.VACANT;
        this.occupant   = null;
    }

    public int        getRoomNumber() { return roomNumber; }
    public RoomStatus getStatus()     { return status; }
    public Patient    getOccupant()   { return occupant; }
    public boolean    isOccupied()    { return status == RoomStatus.OCCUPIED; }

    public void admit(Patient p) {
        this.occupant = p;
        this.status   = RoomStatus.OCCUPIED;
        p.setAssignedRoom(this);
    }

    public void vacate() {
        if (occupant != null) occupant.setAssignedRoom(null);
        this.occupant = null;
        this.status   = RoomStatus.VACANT;
    }

    @Override
    public String toString() {
        if (isOccupied())
            return String.format("Room %d | %sOCCUPIED%s | Patient: %s",
                    roomNumber, ANSI.RED, ANSI.RESET, occupant.getName());
        return String.format("Room %d | %sVACANT%s", roomNumber, ANSI.GREEN, ANSI.RESET);
    }
}


// ─────────────────────────────────────────────
//  CUSTOM COMPARATOR — sort by triage then time
// ─────────────────────────────────────────────

class PatientComparator implements Comparator<Patient> {
    @Override
    public int compare(Patient p1, Patient p2) {
        int levelCmp = Integer.compare(
                p1.getTriageLevel().getPriority(),
                p2.getTriageLevel().getPriority());
        if (levelCmp != 0) return levelCmp;
        // Same triage level → earlier arrival first
        return Long.compare(p1.getTimeAdmitted(), p2.getTimeAdmitted());
    }
}


// ─────────────────────────────────────────────
//  ANSI COLOR HELPER
// ─────────────────────────────────────────────

class ANSI {
    static final String RESET  = "\u001B[0m";
    static final String RED    = "\u001B[31m";
    static final String GREEN  = "\u001B[32m";
    static final String YELLOW = "\u001B[33m";
    static final String CYAN   = "\u001B[36m";
    static final String BOLD   = "\u001B[1m";
    static final String WHITE  = "\u001B[97m";
    static final String BG_RED = "\u001B[41m";
}


// ─────────────────────────────────────────────
//  HOSPITAL CLASS (the Engine)
// ─────────────────────────────────────────────

class Hospital {
    private List<Patient>          allPatients;
    private PriorityQueue<Patient> waitingQueue;
    private List<Doctor>           doctors;
    private List<Room>             rooms;
    private List<String>           fatalityLog;
    private Map<String, Integer>   symptomFrequency;
    private int                    totalAdmitted;
    private int                    totalDischarged;

    public Hospital() {
        allPatients      = new ArrayList<>();
        waitingQueue     = new PriorityQueue<>(new PatientComparator());
        doctors          = new ArrayList<>();
        rooms            = new ArrayList<>();
        fatalityLog      = new LinkedList<>();
        symptomFrequency = new HashMap<>();
        totalAdmitted    = 0;
        totalDischarged  = 0;
        initDoctors();
        initRooms();
    }

    private void initDoctors() {
        doctors.add(new Doctor("Dr. Ananya Rao",   42, Specialty.CARDIOLOGY));
        doctors.add(new Doctor("Dr. Ravi Menon",   38, Specialty.TRAUMA));
        doctors.add(new Doctor("Dr. Priya Nair",   35, Specialty.NEUROLOGY));
        doctors.add(new Doctor("Dr. Suresh Kumar", 50, Specialty.GENERAL));
        doctors.add(new Doctor("Dr. Kavitha Iyer", 45, Specialty.CARDIOLOGY));
    }

    private void initRooms() {
        for (int i = 1; i <= 6; i++) rooms.add(new Room(i));
    }

    // ── Admit ─────────────────────────────────
    public void admitPatient(Patient p) {
        allPatients.add(p);
        waitingQueue.add(p);
        totalAdmitted++;
        for (Symptom s : p.getSymptoms()) {
            symptomFrequency.merge(s.getName(), 1, Integer::sum);
        }
    }

    // ── Time Decay on all active patients ─────
    public void tickTime() {
        for (Patient p : allPatients) {
            if (!p.isDischarged()) p.applyTimeDecay();
        }
    }

    // ── Sorted waiting list ───────────────────
    public List<Patient> getSortedWaiting() {
        List<Patient> waiting = new ArrayList<>();
        for (Patient p : allPatients) {
            if (!p.isDischarged()) waiting.add(p);
        }
        waiting.sort(new PatientComparator());
        return waiting;
    }

    // ── Assign doctor ─────────────────────────
    public String assignDoctor(int patientId, int doctorId) {
        Patient p = findPatient(patientId);
        Doctor  d = findDoctor(doctorId);
        if (p == null)  return "Patient not found.";
        if (d == null)  return "Doctor not found.";
        if (!d.isAvailable()) return "Dr. " + d.getName() + " is currently busy.";
        if (p.getAssignedDoctor() != null) return p.getName() + " already has a doctor assigned.";

        Room freeRoom = getVacantRoom();
        if (freeRoom == null) return "No vacant rooms available.";

        if (d.getSpecialty() != p.getRequiredSpecialty()) {
            return ANSI.YELLOW + "  [!] Specialty mismatch: " + p.getName()
                    + " needs " + p.getRequiredSpecialty()
                    + " but Dr. " + d.getName() + " is " + d.getSpecialty()
                    + ". Assignment forced with penalty." + ANSI.RESET;
        }

        d.setAvailable(false);
        d.setCurrentPatient(p);
        p.setAssignedDoctor(d);
        freeRoom.admit(p);
        return ANSI.GREEN + "  [✔] Dr. " + d.getName() + " assigned to " + p.getName()
                + " in Room " + freeRoom.getRoomNumber() + "." + ANSI.RESET;
    }

    // ── Administer treatment ──────────────────
    public String administerTreatment(int patientId, Treatment t) {
        Patient p = findPatient(patientId);
        if (p == null)                    return "Patient not found.";
        if (p.isDischarged())             return p.getName() + " is already discharged.";
        if (p.getAssignedDoctor() == null) return "Assign a doctor before administering treatment.";

        System.out.println(ANSI.CYAN + "\n  Administering " + t.getName()
                + " to " + p.getName() + "..." + ANSI.RESET);
        t.apply(p);
        return "";
    }

    // ── Discharge ─────────────────────────────
    public String dischargePatient(int patientId) {
        Patient p = findPatient(patientId);
        if (p == null)        return "Patient not found.";
        if (p.isDischarged()) return p.getName() + " is already processed.";

        if (p.getHealthScore() == 0) {
            // Fatality
            String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            String entry = "[" + timestamp + "] FATALITY — " + p.getName()
                    + " | Age " + p.getAge() + " | " + p.getTriageLevel();
            fatalityLog.add(entry);
            saveFatalityToFile(entry);
            p.setDischarged(true);
            freeUpDoctor(p);
            return ANSI.BG_RED + ANSI.WHITE + "  [✘] " + p.getName() + " has been logged as a fatality." + ANSI.RESET;
        }
        if (p.getHealthScore() <= 80 && p.getTriageLevel() == TriageLevel.EMERGENT) {
            return ANSI.RED + "  [!] Cannot discharge — patient is still EMERGENT with health "
                    + p.getHealthScore() + ". Requires health > 80." + ANSI.RESET;
        }
        if (p.getHealthScore() < 80) {
            return ANSI.YELLOW + "  [!] Patient health is " + p.getHealthScore()
                    + ". Needs > 80 to discharge. Continue treatment." + ANSI.RESET;
        }

        p.setDischarged(true);
        freeUpDoctor(p);
        totalDischarged++;
        return ANSI.GREEN + "  [✔] " + p.getName() + " discharged successfully!" + ANSI.RESET;
    }

    private void freeUpDoctor(Patient p) {
        if (p.getAssignedDoctor() != null) {
            Doctor d = p.getAssignedDoctor();
            d.setAvailable(true);
            d.setCurrentPatient(null);
            p.setAssignedDoctor(null);
        }
        if (p.getAssignedRoom() != null) {
            p.getAssignedRoom().vacate();
        }
    }

    // ── Stats ─────────────────────────────────
    public void printStats() {
        System.out.println(ANSI.CYAN + ANSI.BOLD + "\n  ══ HOSPITAL STATISTICS ══" + ANSI.RESET);
        System.out.println("  Total Admitted  : " + totalAdmitted);
        System.out.println("  Total Discharged: " + totalDischarged);
        System.out.println("  Fatalities      : " + fatalityLog.size());
        long active = allPatients.stream().filter(p -> !p.isDischarged()).count();
        System.out.println("  Active Patients : " + active);

        long avail = doctors.stream().filter(Doctor::isAvailable).count();
        System.out.println("  Doctors Available: " + avail + " / " + doctors.size());

        long vacant = rooms.stream().filter(r -> !r.isOccupied()).count();
        System.out.println("  Rooms Vacant    : " + vacant + " / " + rooms.size());

        if (!symptomFrequency.isEmpty()) {
            String top = symptomFrequency.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .get().getKey();
            System.out.println("  Most Common Symptom: " + top);
        }
        System.out.println();
    }

    // ── Helpers ───────────────────────────────
    public Patient findPatient(int id) {
        for (Patient p : allPatients) if (p.getId() == id) return p;
        return null;
    }

    public Doctor findDoctor(int id) {
        for (Doctor d : doctors) if (d.getId() == id) return d;
        return null;
    }

    public Room getVacantRoom() {
        for (Room r : rooms) if (!r.isOccupied()) return r;
        return null;
    }

    public List<Patient> getAllPatients() { return allPatients; }
    public List<Doctor>  getDoctors()    { return doctors; }
    public List<Room>    getRooms()      { return rooms; }
    public List<String>  getFatalityLog(){ return fatalityLog; }

    private void saveFatalityToFile(String entry) {
        try (FileWriter fw = new FileWriter("fatalities.txt", true)) {
            fw.write(entry + "\n");
        } catch (IOException ignored) {}
    }
}


// ─────────────────────────────────────────────
//  ANIMATION HELPERS
// ─────────────────────────────────────────────

class Animator {
    static void loadingBar(String label, int ms) {
        System.out.print("  " + label + " [");
        for (int i = 0; i < 10; i++) {
            try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
            System.out.print("█");
        }
        System.out.println("] Done!");
    }

    static void typewrite(String text, int delayMs) {
        for (char c : text.toCharArray()) {
            System.out.print(c);
            try { Thread.sleep(delayMs); } catch (InterruptedException ignored) {}
        }
        System.out.println();
    }

    static void heartbeat() {
        System.out.print(ANSI.RED + "  ♥  " + ANSI.RESET);
        try { Thread.sleep(200); } catch (InterruptedException ignored) {}
        System.out.print(ANSI.RED + "♥  " + ANSI.RESET);
        try { Thread.sleep(200); } catch (InterruptedException ignored) {}
        System.out.println();
    }

    static void clearScreen() {
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }
}


// ─────────────────────────────────────────────
//  SYMPTOM CATALOGUE (pre-defined choices)
// ─────────────────────────────────────────────

class SymptomCatalogue {
    static final List<Symptom> ALL = Arrays.asList(
        new Symptom("Chest Pain",         Specialty.CARDIOLOGY, TriageLevel.EMERGENT),
        new Symptom("Cardiac Arrest",     Specialty.CARDIOLOGY, TriageLevel.EMERGENT),
        new Symptom("Head Trauma",        Specialty.TRAUMA,     TriageLevel.EMERGENT),
        new Symptom("Severe Bleeding",    Specialty.TRAUMA,     TriageLevel.EMERGENT),
        new Symptom("Seizure",            Specialty.NEUROLOGY,  TriageLevel.URGENT),
        new Symptom("Fracture",           Specialty.TRAUMA,     TriageLevel.URGENT),
        new Symptom("Arrhythmia",         Specialty.CARDIOLOGY, TriageLevel.URGENT),
        new Symptom("Migraine",           Specialty.NEUROLOGY,  TriageLevel.STABLE),
        new Symptom("Fever",              Specialty.GENERAL,    TriageLevel.STABLE),
        new Symptom("Sprain",             Specialty.GENERAL,    TriageLevel.STABLE)
    );

    static void printMenu() {
        System.out.println(ANSI.CYAN + "\n  ── Available Symptoms ──" + ANSI.RESET);
        for (int i = 0; i < ALL.size(); i++) {
            System.out.printf("  [%2d] %s%n", i + 1, ALL.get(i));
        }
    }
}


// ─────────────────────────────────────────────
//  MAIN CLASS : VitalSign
// ─────────────────────────────────────────────

public class VitalSign {

    static Scanner scanner = new Scanner(System.in);
    static Hospital hospital = new Hospital();

    public static void main(String[] args) {
        Animator.clearScreen();
        printBanner();
        Animator.loadingBar("Booting VitalSign System", 60);
        System.out.println(ANSI.GREEN + "\n  System Ready. Welcome to VitalSign ER." + ANSI.RESET);
        pause(1000);

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("  Select option: ");
            hospital.tickTime(); // time passes on every action

            switch (choice) {
                case 1: admitPatient();       break;
                case 2: viewWaitingRoom();    break;
                case 3: assignDoctor();       break;
                case 4: administerTreatment();break;
                case 5: dischargePatient();   break;
                case 6: hospital.printStats();break;
                case 7: viewRooms();          break;
                case 8: viewDoctors();        break;
                case 9: viewFatalityLog();    break;
                case 0: running = false;      break;
                default: System.out.println(ANSI.RED + "  Invalid option." + ANSI.RESET);
            }
            if (running) {
                System.out.print("\n  Press ENTER to continue...");
                scanner.nextLine();
            }
        }
        System.out.println(ANSI.CYAN + "\n  VitalSign system shut down. Stay healthy!\n" + ANSI.RESET);
    }

    // ── MENU 1 : Admit Patient ───────────────
    static void admitPatient() {
        System.out.println(ANSI.BOLD + ANSI.CYAN + "\n  ── ADMIT NEW PATIENT ──" + ANSI.RESET);
        System.out.print("  Patient name : ");
        String name = scanner.nextLine().trim();
        int age = readInt("  Age          : ");

        SymptomCatalogue.printMenu();
        System.out.print("  Select symptoms (comma-separated, e.g. 1,3): ");
        String[] parts = scanner.nextLine().split(",");
        List<Symptom> selected = new ArrayList<>();
        for (String part : parts) {
            try {
                int idx = Integer.parseInt(part.trim()) - 1;
                if (idx >= 0 && idx < SymptomCatalogue.ALL.size())
                    selected.add(SymptomCatalogue.ALL.get(idx));
            } catch (NumberFormatException ignored) {}
        }
        if (selected.isEmpty()) {
            System.out.println(ANSI.RED + "  No valid symptoms. Defaulting to Fever." + ANSI.RESET);
            selected.add(SymptomCatalogue.ALL.get(8));
        }

        Animator.loadingBar("Admitting patient", 40);
        Patient p = new Patient(name, age, selected);
        hospital.admitPatient(p);
        System.out.println();
        Animator.typewrite("  ✔ Patient admitted: " + p.getName()
                + " | ID: " + p.getId()
                + " | Triage: " + p.getTriageLevel()
                + " | Health: " + p.getHealthScore(), 18);
    }

    // ── MENU 2 : View Waiting Room ───────────
    static void viewWaitingRoom() {
        System.out.println(ANSI.BOLD + ANSI.CYAN + "\n  ── WAITING ROOM (Priority Order) ──" + ANSI.RESET);
        List<Patient> list = hospital.getSortedWaiting();
        if (list.isEmpty()) {
            System.out.println("  No active patients.");
            return;
        }
        System.out.printf("  %-5s %-18s %-5s %-12s %-22s %-10s%n",
                "ID", "Name", "Age", "Triage", "Health", "Doctor");
        System.out.println("  " + "─".repeat(75));
        for (Patient p : list) {
            String doc = (p.getAssignedDoctor() != null)
                    ? p.getAssignedDoctor().getName() : "Unassigned";
            System.out.printf("  %-5d %-18s %-5d %-22s %-22s %-10s%n",
                    p.getId(), p.getName(), p.getAge(),
                    p.getTriageTag(), p.getHealthBar(), doc);
        }
    }

    // ── MENU 3 : Assign Doctor ───────────────
    static void assignDoctor() {
        System.out.println(ANSI.BOLD + ANSI.CYAN + "\n  ── ASSIGN DOCTOR ──" + ANSI.RESET);
        viewWaitingRoom();
        int pid = readInt("\n  Enter Patient ID : ");
        System.out.println();
        viewDoctors();
        int did = readInt("\n  Enter Doctor ID  : ");
        System.out.println(hospital.assignDoctor(pid, did));
    }

    // ── MENU 4 : Administer Treatment ────────
    static void administerTreatment() {
        System.out.println(ANSI.BOLD + ANSI.CYAN + "\n  ── ADMINISTER TREATMENT ──" + ANSI.RESET);
        viewWaitingRoom();
        int pid = readInt("\n  Enter Patient ID : ");
        System.out.println("\n  [1] Medication  (+20 HP, safe)");
        System.out.println("  [2] Surgery     (+40 or -10 HP, risky)");
        System.out.println("  [3] Observation (+5 HP, slow)");
        int choice = readInt("  Choose treatment: ");
        Treatment t;
        switch (choice) {
            case 2:  t = new Surgery();     break;
            case 3:  t = new Observation(); break;
            default: t = new Medication();  break;
        }
        String msg = hospital.administerTreatment(pid, t);
        if (!msg.isEmpty()) System.out.println(msg);

        Patient p = hospital.findPatient(pid);
        if (p != null) {
            System.out.println("  Updated Health: " + p.getHealthBar());
            Animator.heartbeat();
        }
    }

    // ── MENU 5 : Discharge ───────────────────
    static void dischargePatient() {
        System.out.println(ANSI.BOLD + ANSI.CYAN + "\n  ── DISCHARGE / ARCHIVE PATIENT ──" + ANSI.RESET);
        viewWaitingRoom();
        int pid = readInt("\n  Enter Patient ID : ");
        Animator.loadingBar("Processing", 30);
        System.out.println(hospital.dischargePatient(pid));
    }

    // ── MENU 7 : View Rooms ──────────────────
    static void viewRooms() {
        System.out.println(ANSI.BOLD + ANSI.CYAN + "\n  ── ER ROOM STATUS ──" + ANSI.RESET);
        for (Room r : hospital.getRooms()) System.out.println("  " + r);
    }

    // ── MENU 8 : View Doctors ────────────────
    static void viewDoctors() {
        System.out.println(ANSI.BOLD + ANSI.CYAN + "\n  ── MEDICAL STAFF ──" + ANSI.RESET);
        for (Doctor d : hospital.getDoctors()) {
            System.out.println("  [" + d.getId() + "] " + d);
        }
    }

    // ── MENU 9 : Fatality Log ────────────────
    static void viewFatalityLog() {
        System.out.println(ANSI.BOLD + ANSI.RED + "\n  ── FATALITY LOG ──" + ANSI.RESET);
        List<String> log = hospital.getFatalityLog();
        if (log.isEmpty()) { System.out.println("  No fatalities recorded."); return; }
        for (String entry : log) System.out.println("  " + entry);
    }

    // ── HELPERS ──────────────────────────────
    static void printBanner() {
        System.out.println(ANSI.RED + ANSI.BOLD);
        System.out.println("  ██╗   ██╗██╗████████╗ █████╗ ██╗      ███████╗██╗ ██████╗ ███╗   ██╗");
        System.out.println("  ██║   ██║██║╚══██╔══╝██╔══██╗██║      ██╔════╝██║██╔════╝ ████╗  ██║");
        System.out.println("  ██║   ██║██║   ██║   ███████║██║      ███████╗██║██║  ███╗██╔██╗ ██║");
        System.out.println("  ╚██╗ ██╔╝██║   ██║   ██╔══██║██║      ╚════██║██║██║   ██║██║╚██╗██║");
        System.out.println("   ╚████╔╝ ██║   ██║   ██║  ██║███████╗ ███████║██║╚██████╔╝██║ ╚████║");
        System.out.println("    ╚═══╝  ╚═╝   ╚═╝   ╚═╝  ╚═╝╚══════╝ ╚══════╝╚═╝ ╚═════╝ ╚═╝  ╚═══╝");
        System.out.println(ANSI.RESET);
        System.out.println(ANSI.CYAN + "         Terminal-Based Medical Triage & Hospital Management System" + ANSI.RESET);
        System.out.println(ANSI.YELLOW + "                     ♥  Every second counts  ♥\n" + ANSI.RESET);
    }

    static void printMenu() {
        Animator.clearScreen();
        printBanner();
        Animator.heartbeat();
        System.out.println(ANSI.BOLD + "  ╔══════════════════════════════════╗");
        System.out.println("  ║         MAIN MENU                ║");
        System.out.println("  ╠══════════════════════════════════╣");
        System.out.println("  ║  [1] Admit New Patient           ║");
        System.out.println("  ║  [2] View Waiting Room           ║");
        System.out.println("  ║  [3] Assign Doctor to Patient    ║");
        System.out.println("  ║  [4] Administer Treatment        ║");
        System.out.println("  ║  [5] Discharge / Archive Patient ║");
        System.out.println("  ║  [6] Hospital Statistics         ║");
        System.out.println("  ║  [7] View Room Status            ║");
        System.out.println("  ║  [8] View Medical Staff          ║");
        System.out.println("  ║  [9] Fatality Log                ║");
        System.out.println("  ║  [0] Exit                        ║");
        System.out.println("  ╚══════════════════════════════════╝" + ANSI.RESET);
    }

    static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int val = Integer.parseInt(scanner.nextLine().trim());
                return val;
            } catch (NumberFormatException e) {
                System.out.println(ANSI.RED + "  Please enter a valid number." + ANSI.RESET);
            }
        }
    }

    static void pause(int ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}
