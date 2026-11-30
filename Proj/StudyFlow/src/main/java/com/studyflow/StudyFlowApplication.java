package com.studyflow;

import com.studyflow.entity.StudyNode;
import com.studyflow.model.ElementType;
import com.studyflow.repository.StudyNodeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class StudyFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(StudyFlowApplication.class, args);
    }

    @Bean
    CommandLineRunner initializePlanner(
            StudyNodeRepository repository) {

        return args -> {
            if (repository.findByParentIsNull().isEmpty()) {
                repository.save(
                        new StudyNode(
                                "StudyFlow",
                                ElementType.PLANNER,
                                null
                        )
                );
            }
        };
    }
}