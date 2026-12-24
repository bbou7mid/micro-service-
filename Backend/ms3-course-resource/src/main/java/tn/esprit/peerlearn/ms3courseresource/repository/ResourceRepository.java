package tn.esprit.peerlearn.ms3courseresource.repository;

import tn.esprit.peerlearn.ms3courseresource.entity.Resource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResourceRepository extends JpaRepository<Resource, Long> {

    List<Resource> findByCourseId(Long courseId);

    boolean existsByCourseId(Long courseId);
}
