package com.studyflow.service;

import com.studyflow.dto.StudyNodeRequest;
import com.studyflow.entity.StudyNode;
import com.studyflow.model.*;
import com.studyflow.repository.StudyNodeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.studyflow.dto.TaskView;
import com.studyflow.strategy.TaskSortStrategy;
import com.studyflow.strategy.DeadlineSortStrategy;
import com.studyflow.strategy.PrioritySortStrategy;
import java.time.LocalDate;

import java.net.URI;
import java.util.*;
import com.studyflow.dto.StudySummary;
import com.studyflow.visitor.StudyStatisticsVisitor;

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

    @Transactional
    public Long addNode(StudyNodeRequest request) {

        if (request.parentId() == null || request.type() == null) {
            throw badRequest("Parent and type are required");
        }

        validateName(request.name());

        StudyNode parent = findNode(request.parentId());

        if (isProtected(request.type())) {
            throw badRequest("This type is created automatically");
        }

        StudyNode node = new StudyNode(
                request.name().trim(),
                request.type(),
                parent
        );

        applyDetails(node, request);

        try {
            StudyGroup group = new StudyGroup(
                    parent.getId(),
                    parent.getName(),
                    parent.getType()
            );

            group.add(buildTree(node, new HashMap<>()));

        } catch (IllegalArgumentException exception) {
            throw badRequest(exception.getMessage());
        }

        repository.save(node);

        if (node.getType() == ElementType.SUBJECT) {

            repository.save(new StudyNode(
                    "Activities",
                    ElementType.ACTIVITIES,
                    node
            ));

            repository.save(new StudyNode(
                    "Resources",
                    ElementType.RESOURCES,
                    node
            ));
        }

        return node.getId();
    }

    @Transactional
    public void updateNode(Long id, StudyNodeRequest request) {

        StudyNode node = findNode(id);

        if (isProtected(node.getType())) {
            throw badRequest("This element cannot be edited");
        }

        if (request.type() != null
                && request.type() != node.getType()) {
            throw badRequest("Element type cannot be changed");
        }

        if (request.parentId() != null
                && !Objects.equals(request.parentId(),
                node.getParent().getId())) {
            throw badRequest("Element parent cannot be changed");
        }

        validateName(request.name());

        node.setName(request.name().trim());

        applyDetails(node, request);

        repository.save(node);
    }

    @Transactional
    public void deleteNode(Long id) {

        StudyNode node = findNode(id);

        if (isProtected(node.getType())) {
            throw badRequest("This element cannot be deleted");
        }

        deleteRecursively(node);
    }

    private void deleteRecursively(StudyNode node) {

        List<StudyNode> children =
                repository.findByParentIdOrderByIdAsc(node.getId());

        for (StudyNode child : children) {
            deleteRecursively(child);
        }

        repository.delete(node);
        repository.flush();
    }

    private void applyDetails(
            StudyNode node,
            StudyNodeRequest request) {

        if (node.getType() == ElementType.ASSIGNMENT
                || node.getType() == ElementType.EXAM
                || node.getType() == ElementType.NOTE
                || node.getType() == ElementType.LINK) {

            if (request.description() != null
                    && request.description().length() > 4000) {
                throw badRequest("Description is too long");
            }

            node.setDescription(request.description());
        }

        if (node.getType() == ElementType.ASSIGNMENT
                || node.getType() == ElementType.EXAM) {

            int minutes = request.estimatedMinutes() == null
                    ? 0 : request.estimatedMinutes();

            if (minutes < 0) {
                throw badRequest("Duration cannot be negative");
            }

            node.setDeadline(request.deadline());

            node.setPriority(request.priority() == null
                    ? Priority.MEDIUM : request.priority());

            node.setEstimatedMinutes(minutes);
            node.setCompleted(Boolean.TRUE.equals(request.completed()));
        }

        if (node.getType() == ElementType.LINK) {
            validateUrl(request.url());
            node.setUrl(request.url().trim());
        }
    }

    private StudyNode findNode(Long id) {

        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Element not found"
                ));
    }

    private void validateName(String name) {

        if (name == null || name.isBlank()) {
            throw badRequest("Name is required");
        }

        if (name.trim().length() > 255) {
            throw badRequest("Name is too long");
        }
    }

    private void validateUrl(String url) {

        if (url == null || url.isBlank() || url.length() > 2000) {
            throw badRequest("A valid URL is required");
        }

        try {
            URI uri = URI.create(url.trim());

            if (uri.getHost() == null
                    || !("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme()))) {

                throw badRequest("Invalid URL");
            }

        } catch (IllegalArgumentException exception) {
            throw badRequest("Invalid URL");
        }
    }

    private boolean isProtected(ElementType type) {

        return type == ElementType.PLANNER
                || type == ElementType.ACTIVITIES
                || type == ElementType.RESOURCES;
    }

    private ResponseStatusException badRequest(String message) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    @Transactional(readOnly = true)
    public StudySummary getSummary(Long nodeId) {

        StudyElement tree = getTree();

        StudyElement selected = nodeId == null
                ? tree : findElement(tree, nodeId);

        if (selected == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Element not found"
            );
        }

        StudyStatisticsVisitor visitor =
                new StudyStatisticsVisitor();

        selected.accept(visitor);

        return visitor.getSummary();
    }

    private StudyElement findElement(
            StudyElement element, Long id) {

        if (Objects.equals(element.getId(), id)) {
            return element;
        }

        for (StudyElement child : element.getChildren()) {

            StudyElement result = findElement(child, id);

            if (result != null) {
                return result;
            }
        }

        return null;
    }

    @Transactional(readOnly = true)
    public List<TaskView> getTasks(
            Long nodeId, String status, String sort) {

        StudyElement tree = getTree();

        if (nodeId != null && findElement(tree, nodeId) == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Element not found"
            );
        }

        List<TaskView> tasks = new ArrayList<>();

        collectTasks(tree, null, nodeId, false, tasks);

        LocalDate today = LocalDate.now();

        switch (status.toUpperCase(Locale.ROOT)) {

            case "ALL" -> {
            }

            case "COMPLETED" ->
                    tasks.removeIf(task -> !task.completed());

            case "PENDING" ->
                    tasks.removeIf(TaskView::completed);

            case "OVERDUE" ->
                    tasks.removeIf(task ->
                            task.completed()
                                    || task.deadline() == null
                                    || !task.deadline().isBefore(today)
                    );

            case "UPCOMING" ->
                    tasks.removeIf(task ->
                            task.completed()
                                    || task.deadline() == null
                                    || task.deadline().isBefore(today)
                                    || task.deadline().isAfter(today.plusDays(7))
                    );

            default -> throw badRequest("Invalid status");
        }

        TaskSortStrategy strategy =
                switch (sort.toUpperCase(Locale.ROOT)) {

                    case "DEADLINE" ->
                            new DeadlineSortStrategy();

                    case "PRIORITY" ->
                            new PrioritySortStrategy();

                    default ->
                            throw badRequest("Invalid sorting option");
                };

        strategy.sort(tasks);

        return tasks;
    }

    private void collectTasks(
            StudyElement element,
            StudyElement subject,
            Long nodeId,
            boolean selected,
            List<TaskView> tasks) {

        boolean included = selected
                || nodeId == null
                || Objects.equals(element.getId(), nodeId);

        if (element.getType() == ElementType.SUBJECT) {
            subject = element;
        }

        if (included && element instanceof StudyItem item) {

            if (item.getType() == ElementType.ASSIGNMENT
                    || item.getType() == ElementType.EXAM) {

                tasks.add(createTaskView(item, subject));
            }
        }

        for (StudyElement child : element.getChildren()) {

            collectTasks(
                    child,
                    subject,
                    nodeId,
                    included,
                    tasks
            );
        }
    }

    private TaskView createTaskView(
            StudyItem item,
            StudyElement subject) {

        return new TaskView(
                item.getId(),
                subject == null ? null : subject.getId(),
                subject == null ? null : subject.getName(),
                item.getName(),
                item.getType(),
                item.getDescription(),
                item.getDeadline(),
                item.getPriority(),
                item.getEstimatedMinutes(),
                item.isCompleted()
        );
    }
}