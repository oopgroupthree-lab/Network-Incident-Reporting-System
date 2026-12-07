package service;

import exceptions.IncidentNotFoundException;
import exceptions.InvalidIncidentException;
import model.Incident;
import model.Technician;
import util.ValidationUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IncidentService {
    private final Map<String, Incident> incidentMap = new HashMap<>();
    private int idCounter = 1;

    public String generateNextId() {
        String id;
        do {
            id = String.format("INC-%03d", idCounter++);
        } while (incidentMap.containsKey(id));
        return id;
    }

    public void addIncident(Incident incident) throws InvalidIncidentException {
        if (incident == null) {
            throw new InvalidIncidentException("Incident cannot be null.");
        }
        ValidationUtil.validateNotEmpty(incident.getIncidentId(), "Incident ID");
        ValidationUtil.validateNotEmpty(incident.getLocation(), "Location");
        ValidationUtil.validateNotEmpty(incident.getDescription(), "Description");
        ValidationUtil.validateSeverity(incident.getSeverity());

        if (incidentMap.containsKey(incident.getIncidentId())) {
            throw new InvalidIncidentException(
                    "Duplicate Incident ID: " + incident.getIncidentId());
        }
        incidentMap.put(incident.getIncidentId(), incident);
    }

    public void loadIncidents(List<Incident> loaded) {
        incidentMap.clear();
        for (Incident inc : loaded) {
            incidentMap.put(inc.getIncidentId(), inc);
            try {
                int num = Integer.parseInt(inc.getIncidentId().replace("INC-", ""));
                if (num >= idCounter) idCounter = num + 1;
            } catch (NumberFormatException ignored) { }
        }
    }

    public List<Incident> getAllIncidents() {
        List<Incident> list = new ArrayList<>(incidentMap.values());
        list.sort(Comparator.comparing(Incident::getIncidentId));
        return list;
    }

    public Incident findById(String id) throws IncidentNotFoundException {
        Incident inc = incidentMap.get(id);
        if (inc == null) {
            throw new IncidentNotFoundException("Incident not found: " + id);
        }
        return inc;
    }

    public void assignTechnician(String id, Technician tech)
            throws IncidentNotFoundException, InvalidIncidentException {
        if (tech == null) {
            throw new InvalidIncidentException("Technician cannot be null.");
        }
        ValidationUtil.validateNotEmpty(tech.getName(), "Technician Name");
        Incident inc = findById(id);
        inc.assignTechnician(tech);
    }

    public void updateStatus(String id, String newStatus)
            throws IncidentNotFoundException, InvalidIncidentException {
        ValidationUtil.validateStatus(newStatus);
        Incident inc = findById(id);
        inc.updateStatus(newStatus);
    }

    public void addNote(String id, String note)
            throws IncidentNotFoundException, InvalidIncidentException {
        ValidationUtil.validateNotEmpty(note, "Note");
        Incident inc = findById(id);
        inc.addNote(note);
    }

    public List<Incident> getOverdueIncidents() {
        List<Incident> overdue = new ArrayList<>();
        for (Incident inc : incidentMap.values()) {
            if (inc.isOverdue()) {
                overdue.add(inc);
            }
        }
        return sortBySeverity(overdue);
    }

    public List<Incident> search(String keyword) {
        return filter("All", "All", "All", keyword);
    }

    public List<Incident> filter(String status, String severity, String category, String keyword) {
        String kw = (keyword == null) ? "" : keyword.trim().toLowerCase();
        List<Incident> results = new ArrayList<>();
        for (Incident inc : incidentMap.values()) {
            if (status != null && !"All".equalsIgnoreCase(status)
                    && !inc.getStatus().equalsIgnoreCase(status)) {
                continue;
            }
            if (severity != null && !"All".equalsIgnoreCase(severity)
                    && !inc.getSeverity().equalsIgnoreCase(severity)) {
                continue;
            }
            if (category != null && !"All".equalsIgnoreCase(category)
                    && !inc.getCategory().equalsIgnoreCase(category)) {
                continue;
            }
            if (!kw.isEmpty()) {
                String techName = (inc.getAssignedTech() != null)
                        ? inc.getAssignedTech().getName().toLowerCase() : "";
                String reporterName = (inc.getReporter() != null)
                        ? inc.getReporter().getName().toLowerCase() : "";
                boolean match = inc.getIncidentId().toLowerCase().contains(kw)
                        || inc.getLocation().toLowerCase().contains(kw)
                        || inc.getDescription().toLowerCase().contains(kw)
                        || inc.getCategory().toLowerCase().contains(kw)
                        || inc.getSpecificDetail().toLowerCase().contains(kw)
                        || techName.contains(kw)
                        || reporterName.contains(kw);
                if (!match) {
                    continue;
                }
            }
            results.add(inc);
        }
        return sortBySeverity(results);
    }

    public List<Incident> sortBySeverity(List<Incident> list) {
        List<Incident> sorted = new ArrayList<>(list);
        sorted.sort(Comparator.comparingInt(IncidentService::severityRank)
                .thenComparing(Incident::getIncidentId));
        return sorted;
    }

    private static int severityRank(Incident inc) {
        switch (inc.getSeverity()) {
            case "Critical": return 1;
            case "High": return 2;
            case "Medium": return 3;
            case "Low": return 4;
            default: return 5;
        }
    }
}
