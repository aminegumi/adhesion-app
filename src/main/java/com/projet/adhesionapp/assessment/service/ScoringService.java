package com.projet.adhesionapp.assessment.service;

import com.projet.adhesionapp.assessment.domain.*;
import com.projet.adhesionapp.assessment.repo.ProfileScoreRepository;
import com.projet.adhesionapp.assessment.repo.TestSessionRepository;
import com.projet.adhesionapp.common.exception.BadRequestException;
import com.projet.adhesionapp.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ScoringService {
    private final ProfileScoreRepository scoreRepo;
    private final TestSessionRepository sessionRepo;

    /** An educational aggregate, not a clinical subscale. */
    @Transactional
    public ProfileScore computeScore(Long sessionId, String dimension) {
        TestSession session = sessionRepo.findForSubmission(sessionId)
            .orElseThrow(() -> new NotFoundException("Session introuvable"));
        if (session.getStatus() != TestSessionStatus.INTERPRETED || session.getAnswers().isEmpty())
            throw new BadRequestException("Session not completed");
        if (!"overall".equalsIgnoreCase(dimension))
            throw new BadRequestException("Only overall aggregation is supported");
        double avg = session.getAnswers().stream().mapToInt(Answer::getEffectiveScore).average().orElseThrow();
        ProfileScore score = scoreRepo.findBySessionId(sessionId).stream()
            .filter(x -> "overall".equals(x.getDimension())).findFirst()
            .orElseGet(() -> ProfileScore.builder().dimension("overall").session(session).user(session.getUser()).build());
        score.setScore(avg);
        score.setComputedAt(Instant.now());
        return scoreRepo.save(score);
    }
}
