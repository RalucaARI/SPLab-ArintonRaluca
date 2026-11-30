package com.studyflow.strategy;

import com.studyflow.dto.TaskView;

import java.util.Comparator;
import java.util.List;

public class DeadlineSortStrategy implements TaskSortStrategy {

    @Override
    public void sort(List<TaskView> tasks) {

        tasks.sort(
                Comparator.comparing(
                        TaskView::deadline,
                        Comparator.nullsLast(
                                Comparator.naturalOrder()
                        )
                ).thenComparing(TaskView::id)
        );
    }
}