package tn.esprit.peerlearn.ms3courseresource.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CourseRequest {

    @NotBlank(message = "Le titre du cours est obligatoire")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "La description est obligatoire")
    private String description;

    @NotNull(message = "Le module est obligatoire")
    @Positive(message = "L'identifiant doit être positif")
    private Long moduleId;
}
