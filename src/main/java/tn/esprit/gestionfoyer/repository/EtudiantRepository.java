package tn.esprit.gestionfoyer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.gestionfoyer.entity.Etudiant;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {
    Optional<Etudiant> findByCin(Long cin);
    List<Etudiant> findByDateNaissanceBetween(Date first_date, Date second_date);
    List<Etudiant> findByDateNaissanceLessThan(Date date);
}
