package tn.esprit.gestionfoyer.service;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.gestionfoyer.entity.Bloc;
import tn.esprit.gestionfoyer.entity.Chambre;
import tn.esprit.gestionfoyer.entity.Etudiant;
import tn.esprit.gestionfoyer.entity.Reservation;
import tn.esprit.gestionfoyer.entity.TypeChambre;
import tn.esprit.gestionfoyer.repository.BlocRepository;
import tn.esprit.gestionfoyer.repository.ChambreRepository;
import tn.esprit.gestionfoyer.repository.EtudiantRepository;
import tn.esprit.gestionfoyer.repository.ReservationRepository;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@AllArgsConstructor
public class ReservationServiceImpl implements IReservationService{

    ReservationRepository reservationRepository;
    EtudiantRepository etudiantRepository;
    BlocRepository blocRepository;
    ChambreRepository chambreRepository;

    @Override
    public List<Reservation> retrieveAllReservations() {
        return reservationRepository.findAll();
    }

    @Override
    public Reservation retrieveReservation(String id) {
        return reservationRepository.findById(id).get();
    }

    @Override
    public Reservation addReservation(Reservation c) {
        return reservationRepository.save(c);
    }

    @Override
    public void removeReservation(String id) {
        reservationRepository.deleteById(id);
    }

    @Override
    public Reservation modifyReservation(Reservation c) {
        return reservationRepository.save(c);
    }

    @Override
    public Reservation assignReservationToEtudiant(String reservationId, Long etudiantId) {
        Etudiant etudiant = etudiantRepository.findById(etudiantId).get();
        Reservation reservation = reservationRepository.findById(reservationId).get();
        Set<Etudiant> etudiants = reservation.getEtudiants();
        if (etudiants == null) {
            etudiants = new HashSet<>();
            reservation.setEtudiants(etudiants);
        }
        etudiants.add(etudiant);
        if (etudiant.getReservations() == null) {
            etudiant.setReservations(new HashSet<>());
        }
        etudiant.getReservations().add(reservation);
        etudiantRepository.save(etudiant);
        return reservationRepository.save(reservation);
    }

    @Override
    @Transactional
    public Reservation ajouterReservation(Long idBloc, Long cinEtudiant) {
        Bloc bloc = blocRepository.findById(idBloc)
                .orElseThrow(() -> new IllegalStateException("Bloc introuvable : " + idBloc));
        Etudiant etudiant = etudiantRepository.findByCin(cinEtudiant)
                .orElseThrow(() -> new IllegalStateException("Étudiant introuvable avec le CIN : " + cinEtudiant));

        Date debutAnneeUniversitaire = debutAnneeUniversitaire();
        Date finAnneeUniversitaire = finAnneeUniversitaire();
        Chambre chambreDisponible = chambreRepository.findByBloc_IdBloc(idBloc).stream()
                .filter(chambre -> chambre.getTypeC() != null)
                .filter(chambre -> reservationRepository
                        .findByChambreAndEstValideTrueAndAnneeUniversitaireBetween(
                                chambre, debutAnneeUniversitaire, finAnneeUniversitaire).size()
                        < capaciteMaximale(chambre.getTypeC()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Aucune chambre disponible dans le bloc " + bloc.getNomBloc()));

        LocalDate aujourdhui = LocalDate.now();
        Date dateReservation = Date.from(aujourdhui.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Reservation reservation = new Reservation();
        reservation.setAnneeUniversitaire(dateReservation);
        reservation.setEstValide(true);
        reservation.setChambre(chambreDisponible);
        reservation.setNumReservation(chambreDisponible.getNumeroChambre() + "-"
                + bloc.getNomBloc() + "-" + aujourdhui.getYear());
        reservation.setEtudiants(new HashSet<>(Set.of(etudiant)));

        if (etudiant.getReservations() == null) {
            etudiant.setReservations(new HashSet<>());
        }
        etudiant.getReservations().add(reservation);
        Reservation reservationEnregistree = reservationRepository.save(reservation);
        etudiantRepository.save(etudiant);
        return reservationEnregistree;
    }

    @Override
    @Transactional
    public Reservation annulerReservation(Long cinEtudiant) {
        Etudiant etudiant = etudiantRepository.findByCin(cinEtudiant)
                .orElseThrow(() -> new IllegalStateException("Étudiant introuvable avec le CIN : " + cinEtudiant));
        Reservation reservation = etudiant.getReservations() == null ? null
                : etudiant.getReservations().stream()
                .filter(Reservation::isEstValide)
                .findFirst()
                .orElse(null);
        if (reservation == null) {
            throw new IllegalStateException("Aucune réservation valide pour le CIN : " + cinEtudiant);
        }

        reservation.setEstValide(false);
        reservation.setChambre(null);
        etudiant.getReservations().remove(reservation);
        if (reservation.getEtudiants() != null) {
            reservation.getEtudiants().remove(etudiant);
        }
        etudiantRepository.save(etudiant);
        return reservationRepository.save(reservation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reservation> getReservationParAnneeUniversitaireEtNomUniversite(
            Date anneeUniversite, String nomUniversite) {
        return reservationRepository
                .findByAnneeUniversitaireAndChambre_Bloc_Foyer_Universite_NomUniversite(
                        anneeUniversite, nomUniversite);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Chambre> getChambresNonReserveParNomUniversiteEtTypeChambre(
            String nomUniversite, TypeChambre type) {
        Date debut = debutAnneeUniversitaire();
        Date fin = finAnneeUniversitaire();
        List<Chambre> chambresNonReservees = new ArrayList<>();
        for (Chambre chambre : chambreRepository
                .findByBloc_Foyer_Universite_NomUniversiteAndTypeC(nomUniversite, type)) {
            boolean estReservee = !reservationRepository
                    .findByChambreAndEstValideTrueAndAnneeUniversitaireBetween(chambre, debut, fin).isEmpty();
            if (!estReservee) {
                chambresNonReservees.add(chambre);
            }
        }
        return chambresNonReservees;
    }

    private int capaciteMaximale(TypeChambre type) {
        switch (type) {
            case SIMPLE:
                return 1;
            case DOUBLE:
                return 2;
            case TRIPLE:
                return 3;
            default:
                throw new IllegalArgumentException("Type de chambre inconnu : " + type);
        }
    }

    private Date debutAnneeUniversitaire() {
        LocalDate aujourdHui = LocalDate.now();
        int anneeDebut = aujourdHui.getMonthValue() >= 9
                ? aujourdHui.getYear()
                : aujourdHui.getYear() - 1;
        return date(anneeDebut, Calendar.SEPTEMBER, 1);
    }

    private Date finAnneeUniversitaire() {
        LocalDate aujourdHui = LocalDate.now();
        int anneeFin = aujourdHui.getMonthValue() >= 9
                ? aujourdHui.getYear() + 1
                : aujourdHui.getYear();
        return date(anneeFin, Calendar.AUGUST, 31);
    }

    private Date date(int annee, int moisCalendar, int jour) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(annee, moisCalendar, jour);
        return calendar.getTime();
    }
}
