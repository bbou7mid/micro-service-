package tn.esprit.peerlearn.ms3courseresource.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResourceResponse {

    private Long id;
    private String title;
    private String type;
    private String url;
    private Long courseId;
}