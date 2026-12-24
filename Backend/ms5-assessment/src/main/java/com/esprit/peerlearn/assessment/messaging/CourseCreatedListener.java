package com.esprit.peerlearn.assessment.messaging;

import com.esprit.peerlearn.assessment.dto.event.CourseCreatedEvent;

import com.esprit.peerlearn.assessment.entity.KnownCourse;
import com.esprit.peerlearn.assessment.repository.KnownCourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.integration.mode", havingValue = "integrated")
public class CourseCreatedListener {

    private final KnownCourseRepository repository;

    @RabbitListener(queues = RabbitConfig.QUEUE_COURSE_CREATED)
    public void onCourseCreated(CourseCreatedEvent event) {
        if (event.courseId() != null) {
            repository.save(new KnownCourse(event.courseId(), event.title()));
        }
    }
}
