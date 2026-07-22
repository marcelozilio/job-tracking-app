package com.example.tracking.dto.request;

import java.time.LocalDate;

// TODO: Épico 3 — usado em ExecutionController
public class ExecutionFilterRequest {

    private String jobKey;
    private LocalDate startDate;
    private LocalDate endDate;
    private int page = 0;
    private int size = 20;

    public String getJobKey() { return jobKey; }
    public void setJobKey(String jobKey) { this.jobKey = jobKey; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }
    public int getSize() { return size; }
    public void setSize(int size) { this.size = size; }
}
