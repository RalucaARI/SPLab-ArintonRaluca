package com.studyflow.service;

import com.studyflow.entity.StudyNode;
import com.studyflow.model.*;
import com.studyflow.repository.StudyNodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class StudyTreeService {

    private final StudyNodeRepository repository;

    public StudyTreeService(StudyNodeRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public StudyElement getTree() {

        StudyNode root = repository.findByParentIsNull()
                .orElseThrow(() ->
                        new IllegalStateException("Planner not found"));

        Map<Long, List<StudyNode>> children = new HashMap<>();

        for (StudyNode node : repository.findAllByOrderByIdAsc()) {
            if (node.getParent() != null) {
                children.computeIfAbsent(
                        node.getParent().getId(),
                        id -> new ArrayList<>()
                ).add(node);
            }
        }

        return buildTree(root, children);
    }

    private StudyElement buildTree(
            StudyNode node,
            Map<Long, List<StudyNode>> children) {

        return switch (node.getType()) {

            case PLANNER, SEMESTER, SUBJECT,
                 ACTIVITIES, RESOURCES -> {

                StudyGroup group = new StudyGroup(
                        node.getId(),
                        node.getName(),
                        node.getType()
                );

                for (StudyNode child : children.getOrDefault(
                        node.getId(), List.of())) {

                    group.add(buildTree(child, children));
                }

                yield group;
            }

            case ASSIGNMENT, EXAM, NOTE, LINK ->
                    new StudyItem(
                            node.getId(),
                            node.getName(),
                            node.getType(),
                            node.getDescription(),
                            node.getDeadline(),
                            node.getPriority(),
                            node.getEstimatedMinutes(),
                            node.isCompleted(),
                            node.getUrl()
                    );
        };
    }
}