package tn.esprit.peerlearn.ms3courseresource.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.esprit.peerlearn.ms3courseresource.dto.ModuleRequest;
import tn.esprit.peerlearn.ms3courseresource.dto.ModuleResponse;
import tn.esprit.peerlearn.ms3courseresource.dto.CourseResponse;
import tn.esprit.peerlearn.ms3courseresource.service.ModuleService;
import tn.esprit.peerlearn.ms3courseresource.service.CourseService;

import java.util.List;

@RestController
@RequestMapping("/api/modules")
@RequiredArgsConstructor
public class ModuleController {

    private final ModuleService moduleService;
    private final CourseService courseService;

    // Créer un module
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ModuleResponse createModule(
            @Valid @RequestBody ModuleRequest request) {

        return moduleService.createModule(request);
    }

    // Afficher tous les modules
    @GetMapping
    public List<ModuleResponse> getAllModules() {

        return moduleService.getAllModules();
    }

    // Afficher un module par ID
    @GetMapping("/{id}")
    public ModuleResponse getModuleById(
            @PathVariable Long id) {

        return moduleService.getModuleById(id);
    }

    // Afficher les cours d'un module
    @GetMapping("/{id}/courses")
    public List<CourseResponse> getCoursesByModule(
            @PathVariable Long id) {

        return courseService.getCoursesByModule(id);
    }

    // Modifier un module
    @PutMapping("/{id}")
    public ModuleResponse updateModule(
            @PathVariable Long id,
            @Valid @RequestBody ModuleRequest request) {

        return moduleService.updateModule(id, request);
    }

    // Supprimer un module
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(@PathVariable Long id) {

        moduleService.deleteModule(id);
    }
}
