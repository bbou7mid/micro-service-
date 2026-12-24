package com.peerlearn.profile.repository;

import com.peerlearn.profile.model.StudentProfile;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {

    boolean existsByAccountId(Long accountId);

    Optional<StudentProfile> findByAccountId(Long accountId);

    /** Tuteurs d'une matiere (STRENGTH), du mieux note au moins bien note. */
    @Query("""
            select distinct p from StudentProfile p join p.subjects s
            where s.courseId = :courseId and s.type = com.peerlearn.profile.model.SubjectType.STRENGTH
            order by p.rating desc, p.ratingCount desc, p.id asc
            """)
    List<StudentProfile> findTutorsByCourseId(@Param("courseId") Long courseId);

    /** Verrou en ecriture : evite de perdre une note si deux evaluations arrivent en meme temps. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from StudentProfile p where p.id = :id")
    Optional<StudentProfile> findByIdForUpdate(@Param("id") Long id);
}
