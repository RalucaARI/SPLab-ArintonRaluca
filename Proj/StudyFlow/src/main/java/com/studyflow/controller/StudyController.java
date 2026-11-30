package com.studyflow.controller;

import com.studyflow.dto.StudyNodeRequest;
import com.studyflow.service.StudyTreeService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.studyflow.dto.StudySummary;
import com.studyflow.model.StudyElement;
import com.studyflow.dto.TaskView;
import java.util.List;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class StudyController {

    private final StudyTreeService service;

    public StudyController(StudyTreeService service) {
        this.service = service;
    }

    @GetMapping("/tree")
    public StudyElement getTree() {
        return service.getTree();
    }

    @PostMapping("/nodes")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> addNode(
            @RequestBody StudyNodeRequest request) {

        Long id = service.addNode(request);

        return Map.of("id", id);
    }

    @PutMapping("/nodes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateNode(
            @PathVariable Long id,
            @RequestBody StudyNodeRequest request) {

        service.updateNode(id, request);
    }

    @DeleteMapping("/nodes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNode(@PathVariable Long id) {

        service.deleteNode(id);
    }

    @GetMapping("/summary")
    public StudySummary getSummary(
            @RequestParam(name = "nodeId", required = false)
            Long nodeId) {

        return service.getSummary(nodeId);
    }

    @GetMapping("/tasks")
    public List<TaskView> getTasks(
            @RequestParam(name = "nodeId", required = false)
            Long nodeId,

            @RequestParam(name = "status", defaultValue = "ALL")
            String status,

            @RequestParam(name = "sort", defaultValue = "DEADLINE")
            String sort) {

        return service.getTasks(nodeId, status, sort);
    }
}