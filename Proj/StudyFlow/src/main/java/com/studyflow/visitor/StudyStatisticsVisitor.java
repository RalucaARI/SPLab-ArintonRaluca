package com.studyflow.visitor;

import com.studyflow.dto.StudySummary;
import com.studyflow.model.StudyGroup;
import com.studyflow.model.StudyItem;

import java.time.LocalDate;

public class StudyStatisticsVisitor implements StudyVisitor {

    private int totalElements;
    private int semesters;
    private int subjects;
    private int assignments;
    private int exams;
    private int notes;
    private int links;
    private int completedTasks;
    private int overdueTasks;
    private int upcomingTasks;

    private long totalStudyMinutes;
    private long completedStudyMinutes;

    private final LocalDate today = LocalDate.now();

    @Override
    public void visit(StudyGroup group) {

        totalElements++;

        switch (group.getType()) {
            case SEMESTER -> semesters++;
            case SUBJECT -> subjects++;
            default -> {
            }
        }
    }

    @Override
    public void visit(StudyItem item) {

        totalElements++;

        switch (item.getType()) {

            case ASSIGNMENT -> {
                assignments++;
                processTask(item);
            }

            case EXAM -> {
                exams++;
                processTask(item);
            }

            case NOTE -> notes++;

            case LINK -> links++;

            default -> {
            }
        }
    }

    private void processTask(StudyItem item) {

        totalStudyMinutes += item.getEstimatedMinutes();

        if (item.isCompleted()) {

            completedTasks++;
            completedStudyMinutes += item.getEstimatedMinutes();

        } else if (item.getDeadline() != null) {

            if (item.getDeadline().isBefore(today)) {

                overdueTasks++;

            } else if (!item.getDeadline()
                    .isAfter(today.plusDays(7))) {

                upcomingTasks++;
            }
        }
    }

    public StudySummary getSummary() {

        int totalTasks = assignments + exams;
        int pendingTasks = totalTasks - completedTasks;

        int percentage = totalTasks == 0 ? 0
                : (int) Math.round(
                completedTasks * 100.0 / totalTasks
        );

        return new StudySummary(
                totalElements,
                semesters,
                subjects,
                assignments,
                exams,
                notes,
                links,
                totalTasks,
                completedTasks,
                pendingTasks,
                overdueTasks,
                upcomingTasks,
                totalStudyMinutes,
                completedStudyMinutes,
                percentage
        );
    }
}