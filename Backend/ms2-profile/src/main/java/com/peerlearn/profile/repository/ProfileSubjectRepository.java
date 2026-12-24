package com.peerlearn.profile.repository;

import com.peerlearn.profile.model.ProfileSubject;
import com.peerlearn.profile.model.SubjectType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProfileSubjectRepository extends JpaRepository<ProfileSubject, Long> {

    Optional<ProfileSubject> findByProfileIdAndCourseIdAndType(Long profileId, Long courseId, SubjectType type);
}
