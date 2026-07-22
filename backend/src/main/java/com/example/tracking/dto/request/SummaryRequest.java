package com.example.tracking.dto.request;

import java.time.LocalDate;
import java.util.List;

// TODO: Épico 3 — usado em SummaryController
public class SummaryRequest {

    private LocalDate date;
    private List<String> jobs;

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public List<String> getJobs() { return jobs; }
    public void setJobs(List<String> jobs) { this.jobs = jobs; }
}
