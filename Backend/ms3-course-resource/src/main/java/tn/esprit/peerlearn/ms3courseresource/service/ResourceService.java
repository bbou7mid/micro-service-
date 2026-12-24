package tn.esprit.peerlearn.ms3courseresource.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import tn.esprit.peerlearn.ms3courseresource.entity.Course;
import tn.esprit.peerlearn.ms3courseresource.entity.Resource;
import tn.esprit.peerlearn.ms3courseresource.dto.ResourceRequest;
import tn.esprit.peerlearn.ms3courseresource.dto.ResourceResponse;
import tn.esprit.peerlearn.ms3courseresource.repository.CourseRepository;
import tn.esprit.peerlearn.ms3courseresource.repository.ResourceRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ResourceService {

    private final ResourceRepository resourceRepository;
    private final CourseRepository courseRepository;

    // Ajouter une ressource à un cours
    public ResourceResponse createResource(
            Long courseId, ResourceRequest request) {

        Course course = findCourse(courseId);

        Resource resource = new Resource();

        resource.setTitle(request.getTitle());
        resource.setType(request.getType());
        resource.setUrl(request.getUrl());
        resource.setCourse(course);

        return toResponse(resourceRepository.save(resource));
    }

    // Afficher les ressources d'un cours
    @Transactional(readOnly = true)
    public List<ResourceResponse> getResourcesByCourse(Long courseId) {

        findCourse(courseId);

        return resourceRepository.findByCourseId(courseId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Rechercher une ressource par ID
    @Transactional(readOnly = true)
    public ResourceResponse getResourceById(Long id) {

        return toResponse(findResource(id));
    }

    // Modifier une ressource
    public ResourceResponse updateResource(
            Long id, ResourceRequest request) {

        Resource resource = findResource(id);

        resource.setTitle(request.getTitle());
        resource.setType(request.getType());
        resource.setUrl(request.getUrl());

        return toResponse(resourceRepository.save(resource));
    }

    // Supprimer une ressource
    public void deleteResource(Long id) {

        Resource resource = findResource(id);

        resourceRepository.delete(resource);
    }

    // Vérifier l'existence du cours
    private Course findCourse(Long id) {

        return courseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cours introuvable avec l'identifiant " + id
                ));
    }

    // Vérifier l'existence de la ressource
    private Resource findResource(Long id) {

        return resourceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Ressource introuvable avec l'identifiant " + id
                ));
    }

    // Convertir une entité Resource en DTO
    private ResourceResponse toResponse(Resource resource) {

        return new ResourceResponse(
                resource.getId(),
                resource.getTitle(),
                resource.getType(),
                resource.getUrl(),
                resource.getCourse().getId()
        );
    }
}
