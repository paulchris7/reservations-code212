package ma.uca.code212;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class ServiceReservations {
    private final Map<String, String> catalogue = Map.of(
        "CAM-01", "Caméra", "VR-01", "Casque VR", "3D-01", "Imprimante 3D"
    );
    private final List<Reservation> reservations = new ArrayList<>();
    private long prochainId = 1;

    public Map<String, String> catalogue() {
        return catalogue;
    }

    public synchronized Reservation reserver(String code, String demandeur,
                                              LocalDateTime debut, LocalDateTime fin) {
        if (code == null || !catalogue.containsKey(code)) {
            throw new IllegalArgumentException("Matériel inconnu");
        }

        var nouvelle = new Reservation(prochainId, code, demandeur, debut, fin);
        if (reservations.stream().anyMatch(nouvelle::chevauche)) {
            throw new IllegalStateException("Créneau déjà occupé");
        }

        reservations.add(nouvelle);
        prochainId++;
        return nouvelle;
    }

    public synchronized boolean annuler(long id) {
        return reservations.removeIf(reservation -> reservation.id() == id);
    }

    public synchronized List<Reservation> lister() {
        return List.copyOf(reservations);
    }

    public synchronized List<Reservation> listerParMateriel(String code) {
        var resultat = new ArrayList<Reservation>();
        for (var reservation : reservations) {
            if (reservation.materiel().equals(code)) {
                resultat.add(reservation);
            }
        }
        return List.copyOf(resultat);
    }

    public record Creneau(LocalDateTime debut, LocalDateTime fin) {}

    public List<Creneau> creneauxDisponibles(String code, LocalDate jour,
                                           LocalTime ouverture, LocalTime fermeture) {
        if (code == null || !catalogue.containsKey(code)) {
            throw new IllegalArgumentException("Matériel inconnu");
        }
        if (!ouverture.isBefore(fermeture)) {
            throw new IllegalArgumentException("L’ouverture doit précéder la fermeture");
        }

        var finJournee = jour.atTime(fermeture);
        var reservationsTriees = listerParMateriel(code).stream()
            .sorted(Comparator.comparing(Reservation::debut))
            .toList();

        var creneaux = new ArrayList<Creneau>();
        var debutLibre = jour.atTime(ouverture);
        for (var reservation : reservationsTriees) {
            if (!reservation.debut().isBefore(finJournee)) {
                break;
            }
            if (reservation.fin().isAfter(debutLibre)) {
                if (reservation.debut().isAfter(debutLibre)) {
                    creneaux.add(new Creneau(debutLibre, reservation.debut()));
                }
                debutLibre = reservation.fin();
                if (!debutLibre.isBefore(finJournee)) {
                    return List.copyOf(creneaux);
                }
            }
        }
        creneaux.add(new Creneau(debutLibre, finJournee));
        return List.copyOf(creneaux);
    }
}
