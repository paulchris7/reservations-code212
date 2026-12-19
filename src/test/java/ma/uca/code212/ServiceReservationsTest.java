package ma.uca.code212;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServiceReservationsTest {
    private final ServiceReservations service = new ServiceReservations();
    private final LocalDateTime debut = LocalDateTime.of(2026, 12, 15, 9, 0);

    @Test
    void reservationValideApparaitDansLaListe() {
        var reservation = service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        assertEquals(1, service.lister().size());
        assertEquals(reservation, service.lister().get(0));
    }

    @Test
    void chevauchementPourLeMemeMaterielEstRefuse() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        assertThrows(IllegalStateException.class, () ->
            service.reserver("CAM-01", "Equipe B", debut.plusMinutes(30), debut.plusHours(2)));
    }

    @Test
    void creneauxAdjacentsSontAutorises() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("CAM-01", "Equipe B", debut.plusHours(1), debut.plusHours(2));
        assertEquals(2, service.lister().size());
    }

    @Test
    void materielsDistinctsPeuventEtreReservesEnMemeTemps() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("VR-01", "Equipe B", debut, debut.plusHours(1));
        assertEquals(2, service.lister().size());
    }

    @Test
    void annulerLibereLeCreneau() {
        var reservation = service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        assertTrue(service.annuler(reservation.id()));
        assertFalse(service.annuler(reservation.id()));
        assertDoesNotThrow(() -> service.reserver("CAM-01", "Equipe B", debut, debut.plusHours(1)));
    }

    @Test
    void refuseUnMaterielInconnu() {
        assertThrows(IllegalArgumentException.class, () ->
            service.reserver("INCONNU", "Equipe A", debut, debut.plusHours(1)));
    }

    @Test
    void refuseUnCreneauSansDuree() {
        assertThrows(IllegalArgumentException.class, () ->
            service.reserver("CAM-01", "Equipe A", debut, debut));
    }

    @Test
    void refuseUnDemandeurVide() {
        assertThrows(IllegalArgumentException.class, () ->
            service.reserver("CAM-01", " ", debut, debut.plusHours(1)));
    }

    @Test
    void listerParMaterielExclutLesAutresMateriels() {
        var camera = service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("VR-01", "Equipe B", debut, debut.plusHours(1));

        assertEquals(List.of(camera), service.listerParMateriel("CAM-01"));
    }

    @Test
    void listerParMaterielRenvoieUneListeVideSansReservationCorrespondante() {
        service.reserver("VR-01", "Equipe A", debut, debut.plusHours(1));

        assertTrue(service.listerParMateriel("CAM-01").isEmpty());
    }

    @Test
    void journeeLibrePourLeMaterielDemande() {
        var jour = debut.toLocalDate();
        var ouverture = LocalTime.of(8, 0);
        var fermeture = LocalTime.of(18, 0);
        service.reserver("VR-01", "Equipe A", jour.atTime(9, 0), jour.atTime(10, 0));

        assertEquals(List.of(new ServiceReservations.Creneau(jour.atTime(ouverture),
                                                              jour.atTime(fermeture))),
                     service.creneauxDisponibles("CAM-01", jour, ouverture, fermeture));
    }

    @Test
    void calculeLesIntervallesLibresDansLOrdreEtRespecteLesBornes() {
        var jour = debut.toLocalDate();
        service.reserver("CAM-01", "Equipe A", jour.atTime(18, 0), jour.atTime(19, 0));
        service.reserver("CAM-01", "Equipe A", jour.atTime(12, 0), jour.atTime(13, 0));
        service.reserver("CAM-01", "Equipe A", jour.atTime(9, 0), jour.atTime(10, 0));
        service.reserver("CAM-01", "Equipe A", jour.atTime(10, 0), jour.atTime(11, 0));
        service.reserver("CAM-01", "Equipe A", jour.atTime(7, 0), jour.atTime(8, 0));

        assertEquals(List.of(
                         new ServiceReservations.Creneau(jour.atTime(8, 0), jour.atTime(9, 0)),
                         new ServiceReservations.Creneau(jour.atTime(11, 0), jour.atTime(12, 0)),
                         new ServiceReservations.Creneau(jour.atTime(13, 0), jour.atTime(18, 0))),
                     service.creneauxDisponibles("CAM-01", jour, LocalTime.of(8, 0),
                                                 LocalTime.of(18, 0)));
    }

    @Test
    void aucunCreneauQuandLaReservationCouvreTouteLaJournee() {
        var jour = debut.toLocalDate();
        service.reserver("CAM-01", "Equipe A", jour.minusDays(1).atTime(23, 0),
                         jour.atTime(19, 0));

        assertTrue(service.creneauxDisponibles("CAM-01", jour, LocalTime.of(8, 0),
                                               LocalTime.of(18, 0)).isEmpty());
    }

    @Test
    void refuseLesCodesDeMaterielInvalidesPourLesDisponibilites() {
        var jour = debut.toLocalDate();
        var ouverture = LocalTime.of(8, 0);
        var fermeture = LocalTime.of(18, 0);

        assertThrows(IllegalArgumentException.class, () ->
            service.creneauxDisponibles("INCONNU", jour, ouverture, fermeture));
        assertThrows(IllegalArgumentException.class, () ->
            service.creneauxDisponibles(null, jour, ouverture, fermeture));
    }

    @Test
    void refuseUneFermetureEgaleOuAnterieureALOuverture() {
        var jour = debut.toLocalDate();
        var ouverture = LocalTime.of(8, 0);

        assertThrows(IllegalArgumentException.class, () ->
            service.creneauxDisponibles("CAM-01", jour, ouverture, ouverture));
        assertThrows(IllegalArgumentException.class, () ->
            service.creneauxDisponibles("CAM-01", jour, ouverture, LocalTime.of(7, 0)));
    }
}
