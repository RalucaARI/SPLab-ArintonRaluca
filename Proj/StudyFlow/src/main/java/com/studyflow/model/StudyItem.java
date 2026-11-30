package com.studyflow.model;

import java.time.LocalDate;
import com.studyflow.visitor.StudyVisitor;

public class StudyItem extends StudyElement {

    private final String description;
    private final LocalDate deadline;
    private final Priority priority;
    private final int estimatedMinutes;
    private final boolean completed;
    private final String url;

    public StudyItem(Long id, String name, ElementType type,
                     String description, LocalDate deadline,
                     Priority priority, int estimatedMinutes,
                     boolean completed, String url) {

        super(id, name, type);

        switch (type) {
            case ASSIGNMENT, EXAM, NOTE, LINK -> {
            }
            default -> throw new IllegalArgumentException("Invalid item type");
        }

        if (estimatedMinutes < 0) {
            throw new IllegalArgumentException("Invalid study duration");
        }

        this.description = description;
        this.deadline = deadline;
        this.priority = priority;
        this.estimatedMinutes = estimatedMinutes;
        this.completed = completed;
        this.url = url;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public Priority getPriority() {
        return priority;
    }

    public int getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public boolean isCompleted() {
        return completed;
    }

    public String getUrl() {
        return url;
    }

    @Override
    public int countElements() {
        return 1;
    }

    @Override
    public void accept(StudyVisitor visitor) {
        visitor.visit(this);
    }
}