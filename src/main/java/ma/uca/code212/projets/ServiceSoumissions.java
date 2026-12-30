package ma.uca.code212.projets;

import java.util.List;

public final class ServiceSoumissions {
    private final DepotSoumissionsJdbc depot;

    public ServiceSoumissions(DepotSoumissionsJdbc depot) {
        this.depot = depot;
    }

    public SoumissionVersion soumettre(String projet, String version, String commitSha) {
        return depot.inserer(projet, version, commitSha);
    }

    public SoumissionVersion enregistrerResultatBuild(String projet, String commitSha, int buildNumber, boolean passed) {
        SoumissionVersion s = depot.trouverParProjetEtSha(projet, commitSha)
            .orElseThrow(() -> new IllegalArgumentException("Aucune soumission pour le SHA " + commitSha));
        StatutSoumission cible = passed ? StatutSoumission.VERIFIED : StatutSoumission.TO_FIX;
        if (s.buildNumber() != null && s.buildNumber().equals(buildNumber) && s.statut() == cible) {
            return s;
        }
        return depot.mettreAJour(new SoumissionVersion(
            s.id(), s.projet(), s.version(), s.commitSha(), cible, buildNumber, s.imageDigest(), false));
    }

    public SoumissionVersion approuverImage(String projet, String commitSha, String imageDigest) {
        SoumissionVersion s = depot.trouverParProjetEtSha(projet, commitSha)
            .orElseThrow(() -> new IllegalArgumentException("Soumission introuvable"));
        if (s.statut() != StatutSoumission.VERIFIED) {
            throw new IllegalStateException("Approbation impossible depuis " + s.statut());
        }
        return depot.mettreAJour(new SoumissionVersion(
            s.id(), s.projet(), s.version(), s.commitSha(), StatutSoumission.DEPLOYING, s.buildNumber(), imageDigest, false));
    }

    public SoumissionVersion enregistrerRecette(String projet, String commitSha, String digestObserve, boolean santeOk) {
        SoumissionVersion s = depot.trouverParProjetEtSha(projet, commitSha)
            .orElseThrow(() -> new IllegalArgumentException("Soumission introuvable"));
        if (s.statut() != StatutSoumission.DEPLOYING) {
            throw new IllegalStateException("Recette impossible depuis " + s.statut());
        }
        boolean valide = santeOk && digestObserve != null && digestObserve.equals(s.imageDigest());
        StatutSoumission cible = valide ? StatutSoumission.READY : StatutSoumission.DEPLOY_FAILED;
        return depot.mettreAJour(new SoumissionVersion(
            s.id(), s.projet(), s.version(), s.commitSha(), cible, s.buildNumber(), s.imageDigest(), false));
    }

    public SoumissionVersion attribuerProductLabel(String projet, String commitSha) {
        SoumissionVersion s = depot.trouverParProjetEtSha(projet, commitSha)
            .orElseThrow(() -> new IllegalArgumentException("Soumission introuvable"));
        if (s.statut() != StatutSoumission.READY) {
            throw new IllegalStateException("Product Label autorisé uniquement en état READY");
        }
        return depot.mettreAJour(new SoumissionVersion(
            s.id(), s.projet(), s.version(), s.commitSha(), s.statut(), s.buildNumber(), s.imageDigest(), true));
    }

    public List<SoumissionVersion> lister(String projet) {
        return depot.listerParProjet(projet);
    }
}
