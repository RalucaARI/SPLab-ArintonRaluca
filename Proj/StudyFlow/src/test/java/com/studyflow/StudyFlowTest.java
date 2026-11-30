package com.studyflow;

import com.studyflow.dto.StudyNodeRequest;
import com.studyflow.dto.StudySummary;
import com.studyflow.dto.TaskView;
import com.studyflow.model.*;
import com.studyflow.service.StudyTreeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:studyflow_test",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.h2.console.enabled=false"
        }
)
class StudyFlowTest {

    @Autowired
    private StudyTreeService service;

    @Test
    void testComposite() {
        StudyGroup planner = new StudyGroup(
                1L, "Planner", ElementType.PLANNER
        );

        StudyGroup semester = new StudyGroup(
                2L, "Semester 1", ElementType.SEMESTER
        );

        StudyGroup subject = new StudyGroup(
                3L, "Design Patterns", ElementType.SUBJECT
        );

        planner.add(semester);
        semester.add(subject);

        assertEquals(3, planner.countElements());

        assertThrows(
                IllegalArgumentException.class,
                () -> planner.add(subject)
        );
    }

    @Test
    void testPlannerOperations() {
        Long rootId = service.getTree().getId();

        Long semesterId = service.addNode(
                request(rootId, "Test Semester", ElementType.SEMESTER)
        );

        Long subjectId = service.addNode(
                request(semesterId, "Test Subject", ElementType.SUBJECT)
        );

        StudyElement semester = service.getTree()
                .getChildren()
                .stream()
                .filter(node -> node.getId().equals(semesterId))
                .findFirst()
                .orElseThrow();

        StudyElement subject = semester.getChildren().get(0);

        assertEquals(2, subject.getChildren().size());

        Long activitiesId = subject.getChildren()
                .stream()
                .filter(node -> node.getType() == ElementType.ACTIVITIES)
                .findFirst()
                .orElseThrow()
                .getId();

        Long assignmentId = service.addNode(
                new StudyNodeRequest(
                        activitiesId,
                        "Assignment",
                        ElementType.ASSIGNMENT,
                        "Test assignment",
                        LocalDate.now().plusDays(5),
                        Priority.HIGH,
                        120,
                        false,
                        null
                )
        );

        Long examId = service.addNode(
                new StudyNodeRequest(
                        activitiesId,
                        "Exam",
                        ElementType.EXAM,
                        "Test exam",
                        LocalDate.now().plusDays(2),
                        Priority.MEDIUM,
                        60,
                        false,
                        null
                )
        );

        StudySummary summary = service.getSummary(subjectId);

        assertEquals(2, summary.totalTasks());
        assertEquals(180, summary.totalStudyMinutes());
        assertEquals(0, summary.completedTasks());

        List<TaskView> byPriority =
                service.getTasks(subjectId, "ALL", "PRIORITY");

        assertEquals(assignmentId, byPriority.get(0).id());

        List<TaskView> byDeadline =
                service.getTasks(subjectId, "ALL", "DEADLINE");

        assertEquals(examId, byDeadline.get(0).id());

        service.updateNode(
                assignmentId,
                new StudyNodeRequest(
                        null,
                        "Updated assignment",
                        ElementType.ASSIGNMENT,
                        "Updated description",
                        LocalDate.now().plusDays(5),
                        Priority.HIGH,
                        120,
                        true,
                        null
                )
        );

        summary = service.getSummary(subjectId);

        assertEquals(1, summary.completedTasks());
        assertEquals(50, summary.completionPercentage());

        assertEquals(
                1,
                service.getTasks(
                        subjectId, "COMPLETED", "PRIORITY"
                ).size()
        );

        assertThrows(
                ResponseStatusException.class,
                () -> service.deleteNode(rootId)
        );

        assertThrows(
                ResponseStatusException.class,
                () -> service.addNode(
                        request(rootId, "Invalid", ElementType.SUBJECT)
                )
        );

        service.deleteNode(semesterId);

        assertThrows(
                ResponseStatusException.class,
                () -> service.getSummary(subjectId)
        );

        assertThrows(
                ResponseStatusException.class,
                () -> service.getSummary(examId)
        );
    }

    private StudyNodeRequest request(
            Long parentId, String name, ElementType type) {

        return new StudyNodeRequest(
                parentId,
                name,
                type,
                null,
                null,
                null,
                0,
                false,
                null
        );
    }
}