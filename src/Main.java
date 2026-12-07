import gui.IncidentTrackerGUI;
import model.*;
import service.IncidentService;
import storage.FileStorage;

import javax.swing.SwingUtilities;
import java.time.LocalDateTime;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        FileStorage storage = new FileStorage("incidents.txt");
        IncidentService service = new IncidentService();

        try {
            List<Incident> saved = storage.loadIncidents();
            if (saved.isEmpty()) {
                seedDemoData(service);
                storage.saveIncidents(service.getAllIncidents());
            } else {
                service.loadIncidents(saved);
            }
        } catch (Exception e) {
            System.err.println("Startup warning: " + e.getMessage());
        }

        SwingUtilities.invokeLater(() -> {
            IncidentTrackerGUI app = new IncidentTrackerGUI(service, storage);
            app.setVisible(true);
        });
    }

    private static void seedDemoData(IncidentService service) throws Exception {
        Reporter rep = new Reporter("U01", "Ababiya");
        Technician tech = new Technician("T01", "Samuel", "Network Security");

        Incident i1 = new ConnectivityIncident(
                service.generateNextId(), "Lab 3", "Wi-Fi completely down",
                "Critical", rep, "Campus-WiFi");
        i1.setCreatedAt(LocalDateTime.now().minusHours(5)); // Demonstrates Overdue flag
        i1.assignTechnician(tech);

        Incident i2 = new HardwareIncident(
                service.generateNextId(), "Server Room", "Router overheating",
                "High", rep, "Cisco-R1");

        Incident i3 = new PerformanceIncident(
                service.generateNextId(), "Library", "Slow internet speeds",
                "Medium", rep, 450);

        Incident i4 = new SecurityIncident(
                service.generateNextId(), "Admin Block", "Unauthorized login attempts",
                "Critical", rep, "Brute Force");
        i4.assignTechnician(tech);
        i4.updateStatus("Resolved");

        service.addIncident(i1);
        service.addIncident(i2);
        service.addIncident(i3);
        service.addIncident(i4);
    }
}
