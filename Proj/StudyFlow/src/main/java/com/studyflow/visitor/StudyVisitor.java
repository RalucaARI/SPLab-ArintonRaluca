package com.studyflow.visitor;

import com.studyflow.model.StudyGroup;
import com.studyflow.model.StudyItem;

public interface StudyVisitor {

    void visit(StudyGroup group);

    void visit(StudyItem item);
}