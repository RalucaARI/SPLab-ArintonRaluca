package com.studyflow.model;

import com.studyflow.visitor.StudyVisitor;
import java.util.List;

public abstract class StudyElement {

    private final Long id;
    private final String name;
    private final ElementType type;

    protected StudyElement(Long id, String name, ElementType type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ElementType getType() {
        return type;
    }

    public List<StudyElement> getChildren() {
        return List.of();
    }

    public abstract int countElements();

    public abstract void accept(StudyVisitor visitor);
}