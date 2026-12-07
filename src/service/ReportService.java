package service;

import model.Incident;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportService {
    public static String generateFullReport(List<Incident> incidents) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== NETWORK INCIDENT SUMMARY REPORT ===\n");
        sb.append("Total Incidents Logged: ").append(incidents.size()).append("\n\n");

        Map<String, Integer> openBySeverity = new HashMap<>();
        Map<String, Integer> byCategory = new HashMap<>();
        Map<String, Integer> techWorkload = new HashMap<>();

        int overdueCount = 0;
        double totalResolutionHours = 0;
        int resolvedCount = 0;

        for (Incident inc : incidents) {
            if (!"Resolved".equalsIgnoreCase(inc.getStatus())
                    && !"Closed".equalsIgnoreCase(inc.getStatus())) {
                openBySeverity.merge(inc.getSeverity(), 1, Integer::sum);
            }
            if (inc.isOverdue()) overdueCount++;

            byCategory.merge(inc.getCategory(), 1, Integer::sum);

            String tech = (inc.getAssignedTech() != null)
                    ? inc.getAssignedTech().getName() : "Unassigned";
            techWorkload.merge(tech, 1, Integer::sum);

            double resHours = inc.getResolutionHours();
            if (resHours >= 0) {
                totalResolutionHours += resHours;
                resolvedCount++;
            }
        }

        sb.append("1. Open Incidents by Severity:\n");
        for (String sev : new String[]{"Critical", "High", "Medium", "Low"}) {
            sb.append("   - ").append(sev).append(": ")
              .append(openBySeverity.getOrDefault(sev, 0)).append("\n");
        }

        sb.append("\n2. Overdue Incidents: ").append(overdueCount).append("\n");

        sb.append("\n3. Average Resolution Time: ");
        if (resolvedCount == 0) {
            sb.append("N/A (no resolved incidents yet)\n");
        } else {
            double avgHours = totalResolutionHours / resolvedCount;
            sb.append(String.format("%.2f hours (%d resolved)\n", avgHours, resolvedCount));
        }

        sb.append("\n4. Category Breakdown:\n");
        for (String cat : new String[]{"Connectivity", "Hardware", "Performance", "Security"}) {
            sb.append("   - ").append(cat).append(": ")
              .append(byCategory.getOrDefault(cat, 0)).append("\n");
        }

        sb.append("\n5. Technician Workload:\n");
        for (Map.Entry<String, Integer> entry : techWorkload.entrySet()) {
            sb.append("   - ").append(entry.getKey()).append(": ")
              .append(entry.getValue()).append(" incident(s)\n");
        }

        return sb.toString();
    }
}
