package com.studyflow.model;

import java.util.ArrayList;
import java.util.List;
import com.studyflow.visitor.StudyVisitor;

public class StudyGroup extends StudyElement {

    private final List<StudyElement> children = new ArrayList<>();

    public StudyGroup(Long id, String name, ElementType type) {
        super(id, name, type);

        switch (type) {
            case PLANNER, SEMESTER, SUBJECT, ACTIVITIES, RESOURCES -> {
            }
            default -> throw new IllegalArgumentException("Invalid group type");
        }
    }

    public void add(StudyElement element) {
        boolean valid = switch (getType()) {
            case PLANNER -> element.getType() == ElementType.SEMESTER;
            case SEMESTER -> element.getType() == ElementType.SUBJECT;
            case SUBJECT -> element.getType() == ElementType.ACTIVITIES
                    || element.getType() == ElementType.RESOURCES;
            case ACTIVITIES -> element.getType() == ElementType.ASSIGNMENT
                    || element.getType() == ElementType.EXAM;
            case RESOURCES -> element.getType() == ElementType.NOTE
                    || element.getType() == ElementType.LINK;
            default -> false;
        };

        if (!valid) {
            throw new IllegalArgumentException("Invalid child element");
        }

        children.add(element);
    }

    public void remove(StudyElement element) {
        children.remove(element);
    }

    @Override
    public List<StudyElement> getChildren() {
        return List.copyOf(children);
    }

    @Override
    public int countElements() {
        int count = 1;

        for (StudyElement element : children) {
            count += element.countElements();
        }

        return count;
    }
    @Override
    public void accept(StudyVisitor visitor) {

        visitor.visit(this);

        for (StudyElement child : children) {
            child.accept(visitor);
        }
    }
}