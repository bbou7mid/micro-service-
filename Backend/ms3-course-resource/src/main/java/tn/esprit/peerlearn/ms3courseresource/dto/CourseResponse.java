package tn.esprit.peerlearn.ms3courseresource.dto;

import lombok.*;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CourseResponse {

    private Long id;
    private String title;
    private String description;
    private int viewsCount;
    private Long moduleId;
    private List<ResourceResponse> resources;
}