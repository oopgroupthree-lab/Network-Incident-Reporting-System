package model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public abstract class Incident implements Trackable, Reportable {
    private String incidentId;
    private String location;
    private String description;
    private String severity;
    private String status;
    private Reporter reporter;
    private Technician assignedTech;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;
    private List<String> notes;

    public Incident(String incidentId, String location, String description,
                    String severity, Reporter reporter) {
        this.incidentId = incidentId;
        this.location = location;
        this.description = description;
        this.severity = severity;
        this.reporter = reporter;
        this.status = "Open";
        this.createdAt = LocalDateTime.now();
        this.notes = new ArrayList<>();
    }

    public String getIncidentId() { return incidentId; }
    public String getLocation() { return location; }
    public String getDescription() { return description; }
    public String getSeverity() { return severity; }
    public Reporter getReporter() { return reporter; }
    public Technician getAssignedTech() { return assignedTech; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
    public List<String> getNotes() { return notes; }

    public void addNote(String note) {
        if (note != null && !note.trim().isEmpty()) {
            this.notes.add(note.trim());
        }
    }

    public void assignTechnician(Technician tech) {
        this.assignedTech = tech;
        if ("Open".equalsIgnoreCase(this.status)) {
            this.status = "In Progress";
        }
    }

    @Override
    public String getStatus() { return status; }

    @Override
    public void updateStatus(String newStatus) {
        this.status = newStatus;
        if ("Resolved".equalsIgnoreCase(newStatus) || "Closed".equalsIgnoreCase(newStatus)) {
            if (this.resolvedAt == null) {
                this.resolvedAt = LocalDateTime.now();
            }
        } else {
            this.resolvedAt = null;
        }
    }

    public boolean isOverdue() {
        if ("Resolved".equalsIgnoreCase(status) || "Closed".equalsIgnoreCase(status)) {
            return false;
        }
        return Duration.between(createdAt, LocalDateTime.now()).toMinutes()
                > getTargetResolutionTime() * 60L;
    }

    public double getResolutionHours() {
        if (resolvedAt == null) {
            return -1;
        }
        return Duration.between(createdAt, resolvedAt).toMinutes() / 60.0;
    }

    public abstract int getTargetResolutionTime();
    public abstract String getCategory();
    public abstract String getSpecificDetail();

    @Override
    public String getSummary() {
        String techName = (assignedTech != null) ? assignedTech.getName() : "Unassigned";
        String overdueFlag = isOverdue() ? " [OVERDUE]" : "";
        return "[" + incidentId + "] " + severity + " | " + location
                + " | Status: " + status + " | Tech: " + techName + overdueFlag;
    }
}
