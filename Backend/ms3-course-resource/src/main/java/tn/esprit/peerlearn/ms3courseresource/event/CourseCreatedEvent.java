package tn.esprit.peerlearn.ms3courseresource.event;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CourseCreatedEvent {

    private Long courseId;
    private String title;
    private Long moduleId;
}
