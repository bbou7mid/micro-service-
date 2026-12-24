package tn.esprit.peerlearn.ms3courseresource.repository;

import tn.esprit.peerlearn.ms3courseresource.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    List<Course> findByModuleId(Long moduleId);

    boolean existsByModuleId(Long moduleId);

    Page<Course> findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String title, String description, Pageable pageable);

    List<Course> findAllByOrderByViewsCountDescIdAsc(Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Course c SET c.viewsCount = c.viewsCount + 1 WHERE c.id = :id")
    int incrementViewsCount(@Param("id") Long id);
}
