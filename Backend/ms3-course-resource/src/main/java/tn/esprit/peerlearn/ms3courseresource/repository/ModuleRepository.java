package tn.esprit.peerlearn.ms3courseresource.repository;

import tn.esprit.peerlearn.ms3courseresource.entity.Module;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ModuleRepository extends JpaRepository<Module, Long> {

}
