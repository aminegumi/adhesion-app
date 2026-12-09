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
    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("requestMappingHandlerMapping")
    org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping mappings;

    private String concrete(com.projet.adhesionapp.identity.security.RoutePolicy.Route route) {
        return route.path().replace("{scenario}", "EXPLAIN_SCORE")
            .replace("{date}", "2026-01-01").replace("{dimension}", "overall")
            .replace("{code}", "SYNTHETIC-DEMO")
            .replaceAll("\\{[^}]+\\}", "9223372036854775807");
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder requestFor(
            com.projet.adhesionapp.identity.security.RoutePolicy.Route route) {
        return request(route.method(), concrete(route)).contentType(MediaType.APPLICATION_JSON).content("{}");
    }

    @Test void allMappedApiRoutesHaveExactlyOneExplicitPolicyAndBodyGuard() {
        var actual = new java.util.HashSet<String>();
        var bodyGuarded = new java.util.HashSet<String>();
        mappings.getHandlerMethods().forEach((mapping, handler) -> {
            for (String pattern : mapping.getPatternValues()) {
                if (!pattern.startsWith("/api/")) continue;
                assertFalse(mapping.getMethodsCondition().getMethods().isEmpty(), "Methodless API mapping "+pattern);
                for (var method : mapping.getMethodsCondition().getMethods()) {
                    String key = method.name()+" "+pattern;
                    assertTrue(actual.add(key), "Duplicate mapping "+key);
                    if (handler.getMethod().isAnnotationPresent(org.springframework.security.access.prepost.PreAuthorize.class))
                        bodyGuarded.add(key);
                }
            }
        });
        var declared = new java.util.HashSet<String>();
        for (var route : com.projet.adhesionapp.identity.security.RoutePolicy.ROUTES) {
            String key = route.method().name()+" "+route.path();
            assertTrue(declared.add(key), "Duplicate policy "+key);
            if (route.access() == com.projet.adhesionapp.identity.security.RoutePolicy.Access.BODY_OWNER)
                assertTrue(bodyGuarded.contains(key), "Missing method guard "+key);
        }
        assertEquals(95, actual.size());
        assertEquals(actual, declared);
    }

    @Test void everyProtectedRouteRejectsAnonymousAndInvalidBearer() throws Exception {
        int tested = 0;
        for (var route : com.projet.adhesionapp.identity.security.RoutePolicy.ROUTES) {
            if (route.access() == com.projet.adhesionapp.identity.security.RoutePolicy.Access.PUBLIC) continue;
            int anonymous = mvc.perform(requestFor(route)).andReturn().getResponse().getStatus();
            assertEquals(401, anonymous, route.method()+" "+route.path()+" anonymous");
            int invalid = mvc.perform(requestFor(route).header("Authorization","Bearer invalid")).andReturn().getResponse().getStatus();
            assertEquals(401, invalid, route.method()+" "+route.path()+" invalid token");
            tested++;
        }
        assertEquals(93, tested);
        mvc.perform(get("/api/not-reviewed")).andExpect(status().isUnauthorized());
    }

    @Test void everyRestrictedRouteRejectsWrongRoleForeignResourceOrRetiredOperation() throws Exception {
        User ordinary = account("route-matrix-user");
        User admin = account("route-matrix-admin");
        admin.setRole("ADMIN");
        em.flush();
        String userToken = sessions.issue(ordinary.getId()), adminToken = sessions.issue(admin.getId());
        int tested = 0;
        for (var route : com.projet.adhesionapp.identity.security.RoutePolicy.ROUTES) {
            switch (route.access()) {
                case ADMIN, OWNER, RESOURCE, RETIRED -> {
                    int result = mvc.perform(requestFor(route).header("Authorization","Bearer "+userToken))
                        .andReturn().getResponse().getStatus();
                    assertEquals(403, result, route.method()+" "+route.path()+" wrong principal");
                    tested++;
                    if (route.access() == com.projet.adhesionapp.identity.security.RoutePolicy.Access.RETIRED) {
                        assertEquals(403, mvc.perform(requestFor(route).header("Authorization","Bearer "+adminToken))
                            .andReturn().getResponse().getStatus(), "Retired route "+route.path());
                    }
                }
                default -> {}
            }
        }
        assertEquals(80, tested);
        mvc.perform(get("/api/not-reviewed").header("Authorization","Bearer "+adminToken)).andExpect(status().isForbidden());
    }

    @Test void everyCreationBodyRejectsAnotherAccount() throws Exception {
        User owner = account("body-owner"), other = account("body-other");
        em.flush();
        String token = sessions.issue(other.getId());
        int tested = 0;
        for (var route : com.projet.adhesionapp.identity.security.RoutePolicy.ROUTES) {
            if (route.access() != com.projet.adhesionapp.identity.security.RoutePolicy.Access.BODY_OWNER) continue;
            String payload = "{\"userId\":"+owner.getId()+",\"testId\":1,\"name\":\"Synthetic\",\"date\":\"2026-01-01\"}";
            int result = mvc.perform(post(route.path()).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization","Bearer "+token).content(payload)).andReturn().getResponse().getStatus();
            assertEquals(403, result, route.path()+" foreign body owner");
            tested++;
        }
        assertEquals(6, tested);
    }

    @Test void adminCannotReadUnconsentedRecordsAndRevokedAccountTokenStaysInvalid() throws Exception {
        User patient = account("consent-denied"), admin = account("consent-admin");
        admin.setRole("ADMIN");
        patient.setConsentGiven(false);
        em.flush();
        String adminToken = sessions.issue(admin.getId()), patientToken = sessions.issue(patient.getId());
        for (String suffix : java.util.List.of("test-results","treatment-plans")) {
            mvc.perform(get("/api/admin/users/"+patient.getId()+"/"+suffix)
                .header("Authorization","Bearer "+adminToken)).andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/users/"+patient.getId()+"/deactivate").header("Authorization","Bearer "+adminToken)).andExpect(status().isOk());
        mvc.perform(post("/api/users/"+patient.getId()+"/activate").header("Authorization","Bearer "+adminToken)).andExpect(status().isOk());
        mvc.perform(get("/api/users/"+patient.getId()).header("Authorization","Bearer "+patientToken)).andExpect(status().isUnauthorized());
    }

    @Test void sessionSubmissionRejectsForeignQuestionAndReplayAndScoreIsBoundToOwner() throws Exception {
        User patient = account("assessment-owner"), other = account("assessment-other");
        var test = com.projet.adhesionapp.assessment.domain.TestDefinition.builder()
            .code("SYNTHETIC-ROUTE-CHECK").title("Synthetic score").version("1").active(true).build();
        em.persist(test);
        var question = com.projet.adhesionapp.assessment.domain.QuestionItem.builder()
            .testDefinition(test).code("Q1").text("Artificial question").orderIndex(1)
            .minScore(0).maxScore(3).reverseScored(true).build();
        em.persist(question);
        test.getQuestions().add(question);
        var session = com.projet.adhesionapp.assessment.domain.TestSession.builder()
            .user(patient).testDefinition(test).startedAt(java.time.Instant.now())
            .status(com.projet.adhesionapp.assessment.domain.TestSessionStatus.IN_PROGRESS).build();
        em.persist(session);
        em.flush();
        String token = sessions.issue(patient.getId()), foreign = sessions.issue(other.getId());
        String submitPath = "/api/sessions/"+session.getId()+"/submit";
        String answer = "[{\"questionId\":"+question.getId()+",\"score\":1}]";
        mvc.perform(post(submitPath).header("Authorization","Bearer "+foreign).contentType(MediaType.APPLICATION_JSON)
            .content(answer)).andExpect(status().isForbidden());
        mvc.perform(post(submitPath).header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON)
            .content("[{\"questionId\":9223372036854775807,\"score\":1}]")).andExpect(status().isBadRequest());
        mvc.perform(post(submitPath).header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON)
            .content(answer)).andExpect(status().isOk()).andExpect(jsonPath("$.totalScore").value(2));
        String scorePath = "/api/scores/"+session.getId()+"/compute/overall";
        mvc.perform(post(scorePath).header("Authorization","Bearer "+foreign)).andExpect(status().isForbidden());
        mvc.perform(post(scorePath).header("Authorization","Bearer "+token)).andExpect(status().isOk())
            .andExpect(jsonPath("$.score").value(2));
        mvc.perform(post(submitPath).header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON)
            .content(answer)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/profiles").header("Authorization","Bearer "+foreign).contentType(MediaType.APPLICATION_JSON)
            .content("{\"userId\":"+other.getId()+",\"sessionIds\":["+session.getId()+"]}")).andExpect(status().isForbidden());
    }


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
