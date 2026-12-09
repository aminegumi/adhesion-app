package com.projet.adhesionapp.assessment.service;

import com.projet.adhesionapp.assessment.domain.*;
import com.projet.adhesionapp.assessment.repo.*;
import com.projet.adhesionapp.common.exception.BadRequestException;
import com.projet.adhesionapp.identity.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScoringServiceTest {
    @Mock ProfileScoreRepository scoreRepo;
    @Mock TestSessionRepository sessionRepo;
    @InjectMocks ScoringService service;

    @Test void computesOnlyCompletedSessionAndBindsPersistedScore() {
        User user = User.builder().id(1L).build();
        TestSession session = TestSession.builder().id(2L).user(user)
            .status(TestSessionStatus.INTERPRETED)
            .answers(List.of(Answer.builder().score(1).build(), Answer.builder().score(3).build())).build();
        when(sessionRepo.findForSubmission(2L)).thenReturn(Optional.of(session));
        when(scoreRepo.findBySessionId(2L)).thenReturn(List.of());
        when(scoreRepo.save(any(ProfileScore.class))).thenAnswer(i -> i.getArgument(0));
        ProfileScore result = service.computeScore(2L,"overall");
        assertEquals(2.0,result.getScore());
        assertSame(user,result.getUser());
        assertSame(session,result.getSession());
    }

    @Test void rejectsUnfinishedSessionAndArbitraryDimension() {
        TestSession session = TestSession.builder().id(2L).status(TestSessionStatus.IN_PROGRESS).build();
        when(sessionRepo.findForSubmission(2L)).thenReturn(Optional.of(session));
        assertThrows(BadRequestException.class, () -> service.computeScore(2L,"overall"));
        session.setStatus(TestSessionStatus.INTERPRETED);
        session.setAnswers(List.of(Answer.builder().score(1).build()));
        assertThrows(BadRequestException.class, () -> service.computeScore(2L,"anxiety"));
        verifyNoInteractions(scoreRepo);
    }
}
