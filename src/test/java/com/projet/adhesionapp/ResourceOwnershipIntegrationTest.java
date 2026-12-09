package com.projet.adhesionapp;

import com.projet.adhesionapp.identity.domain.User;
import com.projet.adhesionapp.identity.security.ResourceOwnership;
import com.projet.adhesionapp.identity.security.SessionTokenService;
import com.projet.adhesionapp.analytics.domain.Prediction;
import com.projet.adhesionapp.treatment.domain.TreatmentPlan;
import com.projet.adhesionapp.treatment.domain.Medication;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.MediaType;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:postgresql://127.0.0.1:5432/adhesion_ownership_test",
    "spring.datasource.username=ownership_ci",
    "spring.datasource.password=isolated-ci-only",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "app.bootstrap-admin.email=",
    "app.bootstrap-admin.password="
})
@AutoConfigureMockMvc
@Transactional
class ResourceOwnershipIntegrationTest {
    @Autowired EntityManager em;
    @Autowired ResourceOwnership ownership;
    @Autowired SessionTokenService sessions;
    @Autowired MockMvc mvc;

    private User account(String name) {
        User user = User.builder().email(name+"@example.invalid").passwordHash("synthetic-hash")
            .displayName(name).birthDate(LocalDate.of(1990,1,1)).gender("Unspecified")
            .role("USER").active(true).build();
        em.persist(user);
        return user;
    }

    private UsernamePasswordAuthenticationToken auth(User user) {
        return UsernamePasswordAuthenticationToken.authenticated(user.getId().toString(), null,
            AuthorityUtils.createAuthorityList("ROLE_USER"));
    }

    @Test void databaseRelationsProtectResourcesAndNestedPlanMedications() throws Exception {
        User alice = account("synthetic-alice"), bob = account("synthetic-bob");
        Prediction prediction = Prediction.builder().user(alice).date(LocalDate.now()).probNonAdherence(.3).build();
        em.persist(prediction);
        TreatmentPlan plan = TreatmentPlan.builder().user(alice).title("Synthetic demo").build();
        em.persist(plan);
        Medication medication = Medication.builder().treatmentPlan(plan).name("Synthetic item").build();
        em.persist(medication);
        em.flush();

        assertTrue(ownership.owns(auth(alice),"prediction",prediction.getId()));
        assertFalse(ownership.owns(auth(bob),"prediction",prediction.getId()));
        assertTrue(ownership.owns(auth(alice),"planMedication",medication.getId()));
        assertFalse(ownership.owns(auth(bob),"planMedication",medication.getId()));
        for (String type : java.util.List.of("prediction","session","dose","profile","recommendation","userMedication","plan","task","planMedication")) {
            assertFalse(ownership.owns(auth(alice),type,Long.MAX_VALUE));
        }

        String tokenA = sessions.issue(alice.getId()), tokenB = sessions.issue(bob.getId());
        mvc.perform(get("/api/treatment-plans/"+plan.getId()+"/medications").header("Authorization","Bearer "+tokenB))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/predictions/user/"+alice.getId()).header("Authorization","Bearer "+tokenB))
            .andExpect(status().isForbidden());
        mvc.perform(delete("/api/predictions/"+prediction.getId()).header("Authorization","Bearer "+tokenB))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/predictions").header("Authorization","Bearer "+tokenB)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"userId\":"+alice.getId()+",\"profileScore\":50,\"recentAdherenceRate\":0.5}"))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/predictions/user/"+alice.getId()).header("Authorization","Bearer "+tokenA))
            .andExpect(status().isOk());
        mvc.perform(delete("/api/predictions/"+prediction.getId()).header("Authorization","Bearer "+tokenA))
            .andExpect(status().isOk());
        em.flush();
        assertFalse(ownership.owns(auth(alice),"prediction",prediction.getId()));
    }
}
