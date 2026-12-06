package borrowbox.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents a Lost or Found campus item report.
 */
public class LostFoundReport {
    private String id;
    private String reporterId;
    private String reporterName;
    private Enums.LostFoundType reportType;
    private String itemName;
    private Enums.ItemCategory category;
    private String description;
    private LocalDate incidentDate;
    private String location;
    private String contactInfo;
    private Enums.LostFoundStatus status;
    private LocalDateTime createdAt;

    public LostFoundReport() {
        this.status = Enums.LostFoundStatus.OPEN;
        this.createdAt = LocalDateTime.now();
        this.incidentDate = LocalDate.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getReporterId() { return reporterId; }
    public void setReporterId(String reporterId) { this.reporterId = reporterId; }

    public String getReporterName() { return reporterName; }
    public void setReporterName(String reporterName) { this.reporterName = reporterName; }

    public Enums.LostFoundType getReportType() { return reportType; }
    public void setReportType(Enums.LostFoundType reportType) { this.reportType = reportType; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public Enums.ItemCategory getCategory() { return category; }
    public void setCategory(Enums.ItemCategory category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getIncidentDate() { return incidentDate; }
    public void setIncidentDate(LocalDate incidentDate) { this.incidentDate = incidentDate; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getContactInfo() { return contactInfo; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }

    public Enums.LostFoundStatus getStatus() { return status; }
    public void setStatus(Enums.LostFoundStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
