package tn.esprit.peerlearn.ms3courseresource.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.context.ApplicationEventPublisher;

import tn.esprit.peerlearn.ms3courseresource.entity.Course;
import tn.esprit.peerlearn.ms3courseresource.entity.Module;
import tn.esprit.peerlearn.ms3courseresource.dto.CourseRequest;
import tn.esprit.peerlearn.ms3courseresource.dto.CourseResponse;
import tn.esprit.peerlearn.ms3courseresource.dto.ResourceResponse;
import tn.esprit.peerlearn.ms3courseresource.repository.CourseRepository;
import tn.esprit.peerlearn.ms3courseresource.repository.ModuleRepository;
import tn.esprit.peerlearn.ms3courseresource.repository.ResourceRepository;
import tn.esprit.peerlearn.ms3courseresource.event.CourseCreatedEvent;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CourseService {

    private final CourseRepository courseRepository;
    private final ModuleRepository moduleRepository;
    private final ResourceRepository resourceRepository;
    private final ApplicationEventPublisher eventPublisher;

    // Créer un cours et préparer son événement
    public CourseResponse createCourse(CourseRequest request) {

        Module module = findModule(request.getModuleId());

        Course course = new Course();

        course.setTitle(request.getTitle());
        course.setDescription(request.getDescription());
        course.setModule(module);
        course.setViewsCount(0);

        Course savedCourse = courseRepository.save(course);

        eventPublisher.publishEvent(
                new CourseCreatedEvent(
                        savedCourse.getId(),
                        savedCourse.getTitle(),
                        module.getId()
                )
        );

        return toResponse(savedCourse);
    }

    // Afficher et rechercher les cours avec pagination
    @Transactional(readOnly = true)
    public Page<CourseResponse> getAllCourses(
            String keyword, int page, int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Paramètres de pagination invalides"
            );
        }

        Pageable pageable = PageRequest.of(
                page, size, Sort.by("id")
        );

        if (keyword == null || keyword.isBlank()) {
            return courseRepository.findAll(pageable)
                    .map(this::toResponse);
        }

        String search = keyword.trim();

        return courseRepository
                .findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                        search, search, pageable)
                .map(this::toResponse);
    }

    // Consulter un cours et augmenter ses vues
    public CourseResponse getCourseById(Long id) {

        int updated = courseRepository.incrementViewsCount(id);

        if (updated == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Cours introuvable avec l'identifiant " + id
            );
        }

        return toResponse(findCourse(id));
    }

    // Afficher les cours d'un module
    @Transactional(readOnly = true)
    public List<CourseResponse> getCoursesByModule(Long moduleId) {

        findModule(moduleId);

        return courseRepository.findByModuleId(moduleId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Afficher les cours populaires
    @Transactional(readOnly = true)
    public List<CourseResponse> getPopularCourses(int limit) {

        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La limite doit être comprise entre 1 et 100"
            );
        }

        return courseRepository
                .findAllByOrderByViewsCountDescIdAsc(
                        PageRequest.of(0, limit))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Modifier un cours
    public CourseResponse updateCourse(
            Long id, CourseRequest request) {

        Course course = findCourse(id);
        Module module = findModule(request.getModuleId());

        course.setTitle(request.getTitle());
        course.setDescription(request.getDescription());
        course.setModule(module);

        return toResponse(courseRepository.save(course));
    }

    // Supprimer un cours
    public void deleteCourse(Long id) {

        Course course = findCourse(id);

        if (resourceRepository.existsByCourseId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible de supprimer un cours contenant des ressources"
            );
        }

        courseRepository.delete(course);
    }

    // Vérifier l'existence d'un cours
    @Transactional(readOnly = true)
    public boolean courseExists(Long id) {

        return courseRepository.existsById(id);
    }

    // Rechercher un cours
    private Course findCourse(Long id) {

        return courseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cours introuvable avec l'identifiant " + id
                ));
    }

    // Rechercher un module
    private Module findModule(Long id) {

        return moduleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Module introuvable avec l'identifiant " + id
                ));
    }

    // Convertir une entité en DTO
    private CourseResponse toResponse(Course course) {

        List<ResourceResponse> resources = course.getResources()
                .stream()
                .map(resource -> new ResourceResponse(
                        resource.getId(),
                        resource.getTitle(),
                        resource.getType(),
                        resource.getUrl(),
                        course.getId()
                ))
                .toList();

        return new CourseResponse(
                course.getId(),
                course.getTitle(),
                course.getDescription(),
                course.getViewsCount(),
                course.getModule().getId(),
                resources
        );
    }
}
