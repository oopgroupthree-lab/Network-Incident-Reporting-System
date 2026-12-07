package storage;

import model.*;

import java.io.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FileStorage {
    private final String filePath;

    public FileStorage(String filePath) {
        this.filePath = filePath;
    }

    public void saveIncidents(List<Incident> incidents) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            for (Incident inc : incidents) {
                String techName = (inc.getAssignedTech() != null)
                        ? inc.getAssignedTech().getName() : "NONE";
                String resolvedStr = (inc.getResolvedAt() != null)
                        ? inc.getResolvedAt().toString() : "NONE";
                String notesStr = String.join(";;", inc.getNotes());

                String line = String.join("|",
                        inc.getCategory(),
                        inc.getIncidentId(),
                        clean(inc.getLocation()),
                        clean(inc.getDescription()),
                        inc.getSeverity(),
                        inc.getStatus(),
                        clean(inc.getReporter().getName()),
                        clean(techName),
                        clean(inc.getSpecificDetail()),
                        inc.getCreatedAt().toString(),
                        resolvedStr,
                        clean(notesStr)
                );
                writer.write(line);
                writer.newLine();
            }
        }
    }

    public List<Incident> loadIncidents() throws IOException {
        List<Incident> list = new ArrayList<>();
        File file = new File(filePath);
        if (!file.exists()) return list;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\\|", -1);
                if (parts.length < 11) continue;

                String category = parts[0];
                String id = parts[1];
                String location = parts[2];
                String description = parts[3];
                String severity = parts[4];
                String status = parts[5];
                String reporterName = parts[6];
                String techName = parts[7];
                String detail = parts[8];
                LocalDateTime createdAt = LocalDateTime.parse(parts[9]);
                LocalDateTime resolvedAt = "NONE".equals(parts[10])
                        ? null : LocalDateTime.parse(parts[10]);
                String notesRaw = parts.length > 11 ? parts[11] : "";

                Reporter reporter = new Reporter("U-" + id, reporterName);
                Incident inc;
                switch (category) {
                    case "Connectivity":
                        inc = new ConnectivityIncident(id, location, description, severity, reporter, detail);
                        break;
                    case "Hardware":
                        inc = new HardwareIncident(id, location, description, severity, reporter, detail);
                        break;
                    case "Performance":
                        int latency = 0;
                        try {
                            latency = Integer.parseInt(detail);
                        } catch (NumberFormatException ignored) { }
                        inc = new PerformanceIncident(id, location, description, severity, reporter, latency);
                        break;
                    case "Security":
                        inc = new SecurityIncident(id, location, description, severity, reporter, detail);
                        break;
                    default:
                        continue;
                }

                inc.setCreatedAt(createdAt);
                if (!"NONE".equals(techName) && !techName.isEmpty()) {
                    inc.assignTechnician(new Technician("T-" + id, techName, "General"));
                }
                inc.updateStatus(status);
                inc.setResolvedAt(resolvedAt);

                if (!notesRaw.isEmpty()) {
                    for (String note : notesRaw.split(";;")) {
                        inc.addNote(note);
                    }
                }
                list.add(inc);
            }
        }
        return list;
    }

    private String clean(String value) {
        if (value == null) return "";
        return value.replace("|", "/").replace("\r", " ").replace("\n", " ");
    }
}
