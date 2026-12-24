package tn.esprit.peerlearn.ms3courseresource.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ModuleRequest {

    @NotBlank(message = "Le nom du module est obligatoire")
    @Size(max = 255)
    private String name;

    @NotBlank(message = "Le niveau est obligatoire")
    @Size(max = 255)
    private String level;
}
