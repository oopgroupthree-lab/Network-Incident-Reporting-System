package gui;

import model.*;
import service.IncidentService;
import service.ReportService;
import storage.FileStorage;
import util.ValidationUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.util.List;

public class IncidentTrackerGUI extends JFrame {
    private final IncidentService service;
    private final FileStorage storage;

    private DefaultTableModel tableModel;
    private JTable incidentTable;
    private JTextField searchField;
    private JComboBox<String> statusFilter, severityFilter, categoryFilter;
    private JTextArea reportArea;

    public IncidentTrackerGUI(IncidentService service, FileStorage storage) {
        this.service = service;
        this.storage = storage;

        setTitle("Network Incident Reporting System — Group 3");
        setSize(980, 620);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Incidents Dashboard", createDashboardPanel());
        tabs.addTab("Log New Incident", createLogFormPanel());
        tabs.addTab("Reports & Analytics", createReportsPanel());
        add(tabs);

        refreshTable();
        refreshReport();
    }

    private JPanel createDashboardPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchField = new JTextField(16);
        statusFilter = new JComboBox<>(new String[]{"All", "Open", "In Progress", "Resolved", "Closed"});
        severityFilter = new JComboBox<>(new String[]{"All", "Critical", "High", "Medium", "Low"});
        categoryFilter = new JComboBox<>(new String[]{"All", "Connectivity", "Hardware", "Performance", "Security"});

        JButton searchBtn = new JButton("Filter");
        JButton resetBtn = new JButton("Reset");

        filterBar.add(new JLabel("Search:"));
        filterBar.add(searchField);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(statusFilter);
        filterBar.add(new JLabel("Severity:"));
        filterBar.add(severityFilter);
        filterBar.add(new JLabel("Category:"));
        filterBar.add(categoryFilter);
        filterBar.add(searchBtn);
        filterBar.add(resetBtn);

        searchBtn.addActionListener(e -> refreshTable());
        statusFilter.addActionListener(e -> refreshTable());
        severityFilter.addActionListener(e -> refreshTable());
        categoryFilter.addActionListener(e -> refreshTable());
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            statusFilter.setSelectedIndex(0);
            severityFilter.setSelectedIndex(0);
            categoryFilter.setSelectedIndex(0);
            refreshTable();
        });

        String[] cols = {"ID", "Category", "Severity", "Status", "Location", "Description", "Tech", "Created", "Overdue"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        incidentTable = new JTable(tableModel);
        incidentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        incidentTable.setRowHeight(24);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton assignBtn = new JButton("Assign Technician");
        JButton statusBtn = new JButton("Update Status");
        JButton notesBtn = new JButton("View / Add Notes");
        JButton refreshBtn = new JButton("Refresh");

        assignBtn.addActionListener(e -> handleAssignTech());
        statusBtn.addActionListener(e -> handleUpdateStatus());
        notesBtn.addActionListener(e -> handleNotes());
        refreshBtn.addActionListener(e -> {
            refreshTable();
            refreshReport();
        });

        actionBar.add(assignBtn);
        actionBar.add(statusBtn);
        actionBar.add(notesBtn);
        actionBar.add(refreshBtn);

        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(incidentTable), BorderLayout.CENTER);
        panel.add(actionBar, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createLogFormPanel() {
        JPanel outer = new JPanel(new BorderLayout(10, 10));
        outer.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        JPanel form = new JPanel(new GridLayout(7, 2, 10, 12));
        JTextField reporterField = new JTextField();
        JComboBox<String> categoryBox = new JComboBox<>(new String[]{"Connectivity", "Hardware", "Performance", "Security"});
        JComboBox<String> severityBox = new JComboBox<>(new String[]{"Low", "Medium", "High", "Critical"});
        JTextField locationField = new JTextField();
        JTextField descField = new JTextField();
        JLabel detailLabel = new JLabel("Affected Network:");
        JTextField detailField = new JTextField();

        categoryBox.addActionListener(e -> {
            String cat = (String) categoryBox.getSelectedItem();
            if ("Connectivity".equals(cat)) detailLabel.setText("Affected Network:");
            else if ("Hardware".equals(cat)) detailLabel.setText("Device Name:");
            else if ("Performance".equals(cat)) detailLabel.setText("Latency (ms):");
            else detailLabel.setText("Threat Type:");
        });

        form.add(new JLabel("Reporter Name:"));
        form.add(reporterField);
        form.add(new JLabel("Category:"));
        form.add(categoryBox);
        form.add(new JLabel("Severity:"));
        form.add(severityBox);
        form.add(new JLabel("Location:"));
        form.add(locationField);
        form.add(new JLabel("Description:"));
        form.add(descField);
        form.add(detailLabel);
        form.add(detailField);

        JButton submitBtn = new JButton("Log Incident");
        submitBtn.addActionListener(e -> {
            try {
                String repName = reporterField.getText().trim();
                String loc = locationField.getText().trim();
                String desc = descField.getText().trim();
                String sev = (String) severityBox.getSelectedItem();
                String cat = (String) categoryBox.getSelectedItem();
                String detail = detailField.getText().trim();

                ValidationUtil.validateNotEmpty(repName, "Reporter Name");
                ValidationUtil.validateNotEmpty(loc, "Location");
                ValidationUtil.validateNotEmpty(desc, "Description");
                ValidationUtil.validateNotEmpty(detail, detailLabel.getText().replace(":", ""));

                String id = service.generateNextId();
                Reporter rep = new Reporter("U-" + id, repName);
                Incident inc;
                if ("Connectivity".equals(cat)) {
                    inc = new ConnectivityIncident(id, loc, desc, sev, rep, detail);
                } else if ("Hardware".equals(cat)) {
                    inc = new HardwareIncident(id, loc, desc, sev, rep, detail);
                } else if ("Performance".equals(cat)) {
                    int latency;
                    try {
                        latency = Integer.parseInt(detail);
                    } catch (NumberFormatException ex) {
                        JOptionPane.showMessageDialog(this, "Latency must be a valid integer.",
                                "Input Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    inc = new PerformanceIncident(id, loc, desc, sev, rep, latency);
                } else {
                    inc = new SecurityIncident(id, loc, desc, sev, rep, detail);
                }

                service.addIncident(inc);
                saveAll();
                refreshTable();
                refreshReport();

                reporterField.setText("");
                locationField.setText("");
                descField.setText("");
                detailField.setText("");

                JOptionPane.showMessageDialog(this, "Incident " + id + " logged successfully!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        form.add(new JLabel());
        form.add(submitBtn);

        outer.add(form, BorderLayout.NORTH);
        return outer;
    }

    private JPanel createReportsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        reportArea = new JTextArea();
        reportArea.setEditable(false);
        reportArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        JButton refreshReportBtn = new JButton("Refresh Report");
        refreshReportBtn.addActionListener(e -> refreshReport());

        panel.add(new JScrollPane(reportArea), BorderLayout.CENTER);
        panel.add(refreshReportBtn, BorderLayout.SOUTH);
        return panel;
    }

    private String getSelectedIncidentId() {
        int row = incidentTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select an incident from the table first.");
            return null;
        }
        return (String) tableModel.getValueAt(row, 0);
    }

    private void handleAssignTech() {
        String id = getSelectedIncidentId();
        if (id == null) return;

        String techName = JOptionPane.showInputDialog(this, "Enter Technician Name:");
        if (techName == null) return;
        String specialty = JOptionPane.showInputDialog(this, "Enter Specialty (e.g. Network Security):", "General");
        if (specialty == null) specialty = "General";

        try {
            service.assignTechnician(id, new Technician("T-" + id, techName.trim(), specialty.trim()));
            saveAll();
            refreshTable();
            refreshReport();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUpdateStatus() {
        String id = getSelectedIncidentId();
        if (id == null) return;

        String[] statuses = {"Open", "In Progress", "Resolved", "Closed"};
        String chosen = (String) JOptionPane.showInputDialog(
                this, "Select new status for " + id + ":", "Update Status",
                JOptionPane.QUESTION_MESSAGE, null, statuses, statuses[1]);
        if (chosen == null) return;

        try {
            service.updateStatus(id, chosen);
            saveAll();
            refreshTable();
            refreshReport();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleNotes() {
        String id = getSelectedIncidentId();
        if (id == null) return;

        try {
            Incident inc = service.findById(id);
            StringBuilder existing = new StringBuilder();
            existing.append(inc.getSummary()).append("\n");
            existing.append("Detail: ").append(inc.getSpecificDetail()).append("\n\nNotes:\n");
            if (inc.getNotes().isEmpty()) {
                existing.append("  (No notes yet)\n");
            } else {
                for (String n : inc.getNotes()) {
                    existing.append("  - ").append(n).append("\n");
                }
            }
            String newNote = JOptionPane.showInputDialog(this, existing + "\nAdd a new note (leave blank to cancel):");
            if (newNote != null && !newNote.trim().isEmpty()) {
                service.addNote(id, newNote);
                saveAll();
                refreshTable();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveAll() {
        try {
            storage.saveIncidents(service.getAllIncidents());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed to save incidents: " + ex.getMessage(),
                    "Storage Warning", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void refreshTable() {
        if (tableModel == null) return;
        tableModel.setRowCount(0);
        String kw = (searchField != null) ? searchField.getText() : "";
        String st = (statusFilter != null) ? (String) statusFilter.getSelectedItem() : "All";
        String sv = (severityFilter != null) ? (String) severityFilter.getSelectedItem() : "All";
        String ct = (categoryFilter != null) ? (String) categoryFilter.getSelectedItem() : "All";

        List<Incident> list = service.filter(st, sv, ct, kw);
        for (Incident inc : list) {
            String tech = (inc.getAssignedTech() != null) ? inc.getAssignedTech().getName() : "Unassigned";
            tableModel.addRow(new Object[]{
                    inc.getIncidentId(),
                    inc.getCategory(),
                    inc.getSeverity(),
                    inc.getStatus(),
                    inc.getLocation(),
                    inc.getDescription(),
                    tech,
                    inc.getCreatedAt().format(ValidationUtil.FORMATTER),
                    inc.isOverdue() ? "OVERDUE" : "On Time"
            });
        }
    }

    private void refreshReport() {
        if (reportArea == null) return;
        reportArea.setText(ReportService.generateFullReport(service.getAllIncidents()));
        reportArea.setCaretPosition(0);
    }
}
