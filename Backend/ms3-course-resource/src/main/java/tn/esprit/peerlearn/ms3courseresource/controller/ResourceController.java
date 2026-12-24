package tn.esprit.peerlearn.ms3courseresource.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.esprit.peerlearn.ms3courseresource.dto.ResourceRequest;
import tn.esprit.peerlearn.ms3courseresource.dto.ResourceResponse;
import tn.esprit.peerlearn.ms3courseresource.service.ResourceService;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ResourceController {

    private final ResourceService resourceService;

    // Ajouter une ressource à un cours
    @PostMapping("/courses/{id}/resources")
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceResponse createResource(
            @PathVariable Long id,
            @Valid @RequestBody ResourceRequest request) {

        return resourceService.createResource(id, request);
    }

    // Afficher les ressources d'un cours
    @GetMapping("/courses/{id}/resources")
    public List<ResourceResponse> getResourcesByCourse(
            @PathVariable Long id) {

        return resourceService.getResourcesByCourse(id);
    }

    // Afficher une ressource par ID
    @GetMapping("/resources/{id}")
    public ResourceResponse getResourceById(
            @PathVariable Long id) {

        return resourceService.getResourceById(id);
    }

    // Modifier une ressource
    @PutMapping("/resources/{id}")
    public ResourceResponse updateResource(
            @PathVariable Long id,
            @Valid @RequestBody ResourceRequest request) {

        return resourceService.updateResource(id, request);
    }

    // Supprimer une ressource
    @DeleteMapping("/resources/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteResource(@PathVariable Long id) {

        resourceService.deleteResource(id);
    }
}
