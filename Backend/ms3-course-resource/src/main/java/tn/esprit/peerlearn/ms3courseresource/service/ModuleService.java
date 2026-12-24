package tn.esprit.peerlearn.ms3courseresource.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import tn.esprit.peerlearn.ms3courseresource.entity.Module;
import tn.esprit.peerlearn.ms3courseresource.dto.ModuleRequest;
import tn.esprit.peerlearn.ms3courseresource.dto.ModuleResponse;
import tn.esprit.peerlearn.ms3courseresource.repository.ModuleRepository;
import tn.esprit.peerlearn.ms3courseresource.repository.CourseRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ModuleService {

    private final ModuleRepository moduleRepository;
    private final CourseRepository courseRepository;

    // Créer un module
    public ModuleResponse createModule(ModuleRequest request) {

        Module module = new Module();

        module.setName(request.getName());
        module.setLevel(request.getLevel());

        return toResponse(moduleRepository.save(module));
    }

    // Afficher tous les modules
    @Transactional(readOnly = true)
    public List<ModuleResponse> getAllModules() {

        return moduleRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Rechercher un module par ID
    @Transactional(readOnly = true)
    public ModuleResponse getModuleById(Long id) {

        return toResponse(findModule(id));
    }

    // Modifier un module
    public ModuleResponse updateModule(
            Long id, ModuleRequest request) {

        Module module = findModule(id);

        module.setName(request.getName());
        module.setLevel(request.getLevel());

        return toResponse(moduleRepository.save(module));
    }

    // Supprimer un module
    public void deleteModule(Long id) {

        Module module = findModule(id);

        if (courseRepository.existsByModuleId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible de supprimer un module contenant des cours"
            );
        }

        moduleRepository.delete(module);
    }

    // Vérifier l'existence du module
    private Module findModule(Long id) {

        return moduleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Module introuvable avec l'identifiant " + id
                ));
    }

    // Convertir une entité en DTO
    private ModuleResponse toResponse(Module module) {

        return new ModuleResponse(
                module.getId(),
                module.getName(),
                module.getLevel()
        );
    }
}
