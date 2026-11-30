package com.studyflow.dto;

public record StudySummary(
        int totalElements,
        int semesters,
        int subjects,
        int assignments,
        int exams,
        int notes,
        int links,
        int totalTasks,
        int completedTasks,
        int pendingTasks,
        int overdueTasks,
        int upcomingTasks,
        long totalStudyMinutes,
        long completedStudyMinutes,
        int completionPercentage
) {
}