package tn.esprit.gestionfoyer.service;

import tn.esprit.gestionfoyer.entity.Reservation;
import tn.esprit.gestionfoyer.entity.Chambre;
import tn.esprit.gestionfoyer.entity.TypeChambre;

import java.util.Date;
import java.util.List;

public interface IReservationService {

    public List<Reservation> retrieveAllReservations();
    public Reservation retrieveReservation(String id);
    public Reservation addReservation(Reservation c);
    public void removeReservation(String id);
    public Reservation modifyReservation(Reservation c);

    public Reservation assignReservationToEtudiant(String reservationId, Long etudiantId);

    public Reservation ajouterReservation(Long idBloc, Long cinEtudiant);
    public Reservation annulerReservation(Long cinEtudiant);
    public List<Reservation> getReservationParAnneeUniversitaireEtNomUniversite(
            Date anneeUniversite, String nomUniversite);
    public List<Chambre> getChambresNonReserveParNomUniversiteEtTypeChambre(
            String nomUniversite, TypeChambre type);
}
