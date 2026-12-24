package tn.esprit.peerlearn.ms3courseresource.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.esprit.peerlearn.ms3courseresource.dto.CourseRequest;
import tn.esprit.peerlearn.ms3courseresource.dto.CourseResponse;
import tn.esprit.peerlearn.ms3courseresource.service.CourseService;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    // Créer un cours
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponse createCourse(
            @Valid @RequestBody CourseRequest request) {

        return courseService.createCourse(request);
    }

    // Afficher et rechercher les cours avec pagination
    @GetMapping
    public Page<CourseResponse> getAllCourses(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return courseService.getAllCourses(keyword, page, size);
    }

    // Consulter un cours et augmenter ses vues
    @GetMapping("/{id}")
    public CourseResponse getCourseById(
            @PathVariable Long id) {

        return courseService.getCourseById(id);
    }

    // Afficher les cours les plus populaires
    @GetMapping("/popular")
    public List<CourseResponse> getPopularCourses(
            @RequestParam(defaultValue = "5") int limit) {

        return courseService.getPopularCourses(limit);
    }

    // Modifier un cours
    @PutMapping("/{id}")
    public CourseResponse updateCourse(
            @PathVariable Long id,
            @Valid @RequestBody CourseRequest request) {

        return courseService.updateCourse(id, request);
    }

    // Supprimer un cours
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(@PathVariable Long id) {

        courseService.deleteCourse(id);
    }

    // Vérifier l'existence d'un cours
    @GetMapping("/{id}/exists")
    public boolean courseExists(@PathVariable Long id) {

        return courseService.courseExists(id);
    }
}
