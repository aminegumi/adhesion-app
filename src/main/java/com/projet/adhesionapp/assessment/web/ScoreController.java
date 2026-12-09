package com.projet.adhesionapp.assessment.web;


import com.projet.adhesionapp.assessment.domain.ProfileScore;
import com.projet.adhesionapp.assessment.service.ScoringService;
import lombok.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/scores")
@RequiredArgsConstructor
public class ScoreController {

    private final ScoringService scoringService;

    @PostMapping("/{sessionId}/compute/{dimension}")
    public com.projet.adhesionapp.assessment.model.ProfileScoreDto compute(
            @PathVariable Long sessionId,
            @PathVariable String dimension) {
        ProfileScore result = scoringService.computeScore(sessionId, dimension);
        return new com.projet.adhesionapp.assessment.model.ProfileScoreDto(result.getDimension(), result.getScore());
    }
}
