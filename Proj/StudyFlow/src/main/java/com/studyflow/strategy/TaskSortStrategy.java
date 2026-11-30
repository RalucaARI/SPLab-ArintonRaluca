package com.studyflow.strategy;

import com.studyflow.dto.TaskView;

import java.util.List;

public interface TaskSortStrategy {

    void sort(List<TaskView> tasks);
}