package com.projet.adhesionapp.identity.security;

import jakarta.persistence.EntityManager;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;

/** Resolve resource owners from persisted relationships, not client claims. */
@Service
public class ResourceOwnership {
    private static final Map<String,String> QUERIES = Map.of(
        "prediction", "select count(e) from Prediction e where e.id=:id and e.user.id=:owner",
        "session", "select count(e) from TestSession e where e.id=:id and e.user.id=:owner",
        "dose", "select count(e) from DoseLog e where e.id=:id and e.user.id=:owner",
        "profile", "select count(e) from PsychologicalProfile e where e.id=:id and e.user.id=:owner",
        "recommendation", "select count(e) from Recommendation e where e.id=:id and e.user.id=:owner",
        "userMedication", "select count(e) from UserMedication e where e.id=:id and e.user.id=:owner",
        "plan", "select count(e) from TreatmentPlan e where e.id=:id and e.user.id=:owner",
        "task", "select count(e) from DailyTask e where e.id=:id and e.treatmentPlan.user.id=:owner",
        "planMedication", "select count(e) from Medication e where e.id=:id and e.treatmentPlan.user.id=:owner"
    );
    private final EntityManager em;
    public ResourceOwnership(EntityManager em) { this.em = em; }

    private Long principal(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return null;
        try {
            long id = Long.parseLong(auth.getName());
            return id > 0 ? id : null;
        } catch (NumberFormatException e) { return null; }
    }

    public boolean ownUser(Authentication auth, Long id) {
        Long owner = principal(auth);
        return owner != null && owner.equals(id);
    }

    @Transactional(readOnly = true)
    public boolean owns(Authentication auth, String type, Long id) {
        Long owner = principal(auth);
        String query = QUERIES.get(type);
        if (owner == null || id == null || id <= 0 || query == null) return false;
        return em.createQuery(query, Long.class).setParameter("id", id)
            .setParameter("owner", owner).getSingleResult() == 1L;
    }
}
