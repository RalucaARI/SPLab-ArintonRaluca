package com.studyflow.dto;

import com.studyflow.model.ElementType;
import com.studyflow.model.Priority;

import java.time.LocalDate;

public record StudyNodeRequest(
        Long parentId,
        String name,
        ElementType type,
        String description,
        LocalDate deadline,
        Priority priority,
        Integer estimatedMinutes,
        Boolean completed,
        String url
) {
}