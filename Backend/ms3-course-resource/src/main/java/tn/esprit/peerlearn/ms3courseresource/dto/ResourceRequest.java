package tn.esprit.peerlearn.ms3courseresource.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResourceRequest {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "Le type est obligatoire")
    @Size(max = 255)
    private String type;

    @NotBlank(message = "L'URL est obligatoire")
    @Size(max = 2048)
    @Pattern(
            regexp = "^https?://\\S+$",
            message = "L'URL doit commencer par http:// ou https://"
    )
    private String url;
}
