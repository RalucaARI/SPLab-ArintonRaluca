package com.studyflow.dto;

import com.studyflow.model.ElementType;
import com.studyflow.model.Priority;

import java.time.LocalDate;

public record TaskView(
        Long id,
        Long subjectId,
        String subjectName,
        String name,
        ElementType type,
        String description,
        LocalDate deadline,
        Priority priority,
        int estimatedMinutes,
        boolean completed
) {
}