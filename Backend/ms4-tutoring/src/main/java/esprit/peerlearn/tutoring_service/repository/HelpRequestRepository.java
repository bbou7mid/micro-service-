package esprit.peerlearn.tutoring_service.repository;

import esprit.peerlearn.tutoring_service.entity.HelpRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HelpRequestRepository extends JpaRepository<HelpRequest, Long> {

    /** Une seule acceptation gagne, meme si plusieurs arrivent au meme moment : les autres recoivent 0. */
    @Modifying
    @Query("update HelpRequest r set r.status = 'MATCHED' where r.id = :id and r.status = 'OPEN'")
    int markMatched(@Param("id") Long id);
}
