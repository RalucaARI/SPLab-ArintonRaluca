package com.studyflow.repository;

import com.studyflow.entity.StudyNode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudyNodeRepository
        extends JpaRepository<StudyNode, Long> {

    Optional<StudyNode> findByParentIsNull();

    List<StudyNode> findByParentIdOrderByIdAsc(Long parentId);

    List<StudyNode> findAllByOrderByIdAsc();
}