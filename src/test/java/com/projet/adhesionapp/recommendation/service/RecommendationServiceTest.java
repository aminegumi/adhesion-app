package com.projet.adhesionapp.recommendation.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.projet.adhesionapp.ai.service.OpenAIService;
import com.projet.adhesionapp.common.exception.NotFoundException;
import com.projet.adhesionapp.identity.domain.User;
import com.projet.adhesionapp.identity.service.UserService;
import com.projet.adhesionapp.profile.domain.PsychologicalProfile;
import com.projet.adhesionapp.profile.service.PsychologicalProfileService;
import com.projet.adhesionapp.recommendation.domain.Recommendation;
import com.projet.adhesionapp.recommendation.model.RecommendationDto;
import com.projet.adhesionapp.recommendation.repo.RecommendationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires complets pour RecommendationService
 * Conforme au PAQ - Couverture minimale 80%
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RecommendationService Unit Tests")
class RecommendationServiceTest {

    @Mock
    private RecommendationRepository recommendationRepository;

    @Mock
    private UserService userService;

    @Mock
    private PsychologicalProfileService profileService;

    @Mock
    private OpenAIService openAIService;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private RecommendationService recommendationService;

    private User testUser;
    private PsychologicalProfile testProfile;
    private Recommendation testRecommendation;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .email("patient@example.com")
                .displayName("Test Patient")
                .active(true)
                .build();

        testProfile = PsychologicalProfile.builder()
                .id(1L)
                .user(testUser)
                .profileType("Anxious-Depressive")
                .adherenceRiskScore(0.6)
                .summary("Patient shows elevated anxiety and depression scores.")
                .status(PsychologicalProfile.ProfileStatus.ACTIVE)
                .build();

        testRecommendation = Recommendation.builder()
                .id(1L)
                .user(testUser)
                .profile(testProfile)
                .category("Mental Health")
                .priority(1)
                .title("Practice daily mindfulness")
                .description("Engage in 10 minutes of mindfulness meditation each morning")
                .difficulty(Recommendation.Difficulty.EASY)
                .timeFrame("Daily")
                .status(Recommendation.RecommendationStatus.ACTIVE)
                .completed(false)
                .createdAt(Instant.now())
                .build();
    }

    @Nested
    @DisplayName("Local educational recommendations")
    class GenerateRecommendationsTests {
        @Test void producesOnlyFixedEducationalExamples() {
            when(userService.findById(1L)).thenReturn(testUser);
            when(profileService.getLatestProfile(1L)).thenReturn(testProfile);
            when(recommendationRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));
            List<Recommendation> result = recommendationService.generateRecommendations(1L);
            assertEquals(2,result.size());
            assertEquals("Review the demo data",result.get(0).getTitle());
            assertEquals("Review score limitations",result.get(1).getTitle());
            assertTrue(result.get(0).getDescription().contains("not medical advice"));
            assertTrue(result.stream().allMatch(r -> r.getUser() == testUser && r.getProfile() == testProfile));
            verifyNoInteractions(openAIService);
            verify(recommendationRepository).saveAll(anyList());
        }

        @Test void rejectsMissingProfileBeforeGenerating() {
            when(userService.findById(1L)).thenReturn(testUser);
            when(profileService.getLatestProfile(1L)).thenReturn(null);
            assertThrows(NotFoundException.class, () -> recommendationService.generateRecommendations(1L));
            verifyNoInteractions(openAIService,recommendationRepository);
        }
    }

    @Nested
    @DisplayName("Get Recommendations Tests")
    class GetRecommendationsTests {

        @Test
        @DisplayName("Should get active recommendations for user")
        void shouldGetActiveRecommendationsForUser() {
            // Given
            when(recommendationRepository.findByUserIdAndCompletedFalseOrderByPriorityAsc(1L))
                    .thenReturn(List.of(testRecommendation));

            // When
            List<Recommendation> result = recommendationService.getActiveRecommendations(1L);

            // Then
            assertEquals(1, result.size());
            assertFalse(result.get(0).getCompleted());
        }

        @Test
        @DisplayName("Should get all user recommendations")
        void shouldGetAllUserRecommendations() {
            // Given
            when(recommendationRepository.findByUserIdOrderByPriorityAsc(1L))
                    .thenReturn(List.of(testRecommendation));

            // When
            List<Recommendation> result = recommendationService.getUserRecommendations(1L);

            // Then
            assertEquals(1, result.size());
        }
    }

    @Nested
    @DisplayName("Complete Recommendation Tests")
    class CompleteRecommendationTests {

        @Test
        @DisplayName("Should complete recommendation with feedback")
        void shouldCompleteRecommendationWithFeedback() {
            // Given
            when(recommendationRepository.findById(1L)).thenReturn(Optional.of(testRecommendation));
            when(recommendationRepository.save(any(Recommendation.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // When
            Recommendation result = recommendationService.completeRecommendation(1L, "Very helpful!");

            // Then
            assertTrue(result.getCompleted());
            assertNotNull(result.getCompletedAt());
            assertEquals(Recommendation.RecommendationStatus.COMPLETED, result.getStatus());
            assertEquals("Very helpful!", result.getUserFeedback());
        }

        @Test
        @DisplayName("Should throw exception when recommendation not found for completion")
        void shouldThrowExceptionWhenRecommendationNotFoundForCompletion() {
            // Given
            when(recommendationRepository.findById(999L)).thenReturn(Optional.empty());

            // When & Then
            assertThrows(NotFoundException.class,
                    () -> recommendationService.completeRecommendation(999L, "feedback"));
        }
    }

    @Nested
    @DisplayName("Dismiss Recommendation Tests")
    class DismissRecommendationTests {

        @Test
        @DisplayName("Should dismiss recommendation with reason")
        void shouldDismissRecommendationWithReason() {
            // Given
            when(recommendationRepository.findById(1L)).thenReturn(Optional.of(testRecommendation));
            when(recommendationRepository.save(any(Recommendation.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // When
            Recommendation result = recommendationService.dismissRecommendation(1L, "Not applicable to my situation");

            // Then
            assertEquals(Recommendation.RecommendationStatus.DISMISSED, result.getStatus());
            assertEquals("Not applicable to my situation", result.getUserFeedback());
        }

        @Test
        @DisplayName("Should throw exception when recommendation not found for dismissal")
        void shouldThrowExceptionWhenRecommendationNotFoundForDismissal() {
            // Given
            when(recommendationRepository.findById(999L)).thenReturn(Optional.empty());

            // When & Then
            assertThrows(NotFoundException.class,
                    () -> recommendationService.dismissRecommendation(999L, "reason"));
        }
    }

    @Nested
    @DisplayName("DTO Conversion Tests")
    class DtoConversionTests {

        @Test
        @DisplayName("Should convert recommendation to DTO")
        void shouldConvertRecommendationToDto() {
            // When
            RecommendationDto dto = recommendationService.toDto(testRecommendation);

            // Then
            assertNotNull(dto);
            assertEquals(1L, dto.id());
            assertEquals(1L, dto.userId());
            assertEquals(1L, dto.profileId());
            assertEquals("Mental Health", dto.category());
            assertEquals(1, dto.priority());
            assertEquals("Practice daily mindfulness", dto.title());
            assertEquals("Engage in 10 minutes of mindfulness meditation each morning", dto.description());
            assertEquals("Daily", dto.timeFrame());
            assertEquals("EASY", dto.difficulty());
            assertEquals("ACTIVE", dto.status());
            assertFalse(dto.completed());
        }

        @Test
        @DisplayName("Should convert recommendation to DTO with null profile")
        void shouldConvertRecommendationToDtoWithNullProfile() {
            // Given
            testRecommendation.setProfile(null);

            // When
            RecommendationDto dto = recommendationService.toDto(testRecommendation);

            // Then
            assertNotNull(dto);
            assertNull(dto.profileId());
        }

        @Test
        @DisplayName("Should convert recommendation to DTO with null difficulty")
        void shouldConvertRecommendationToDtoWithNullDifficulty() {
            // Given
            testRecommendation.setDifficulty(null);

            // When
            RecommendationDto dto = recommendationService.toDto(testRecommendation);

            // Then
            assertNotNull(dto);
            assertNull(dto.difficulty());
        }

        @Test
        @DisplayName("Should convert recommendation to DTO with null status")
        void shouldConvertRecommendationToDtoWithNullStatus() {
            // Given
            testRecommendation.setStatus(null);

            // When
            RecommendationDto dto = recommendationService.toDto(testRecommendation);

            // Then
            assertNotNull(dto);
            assertNull(dto.status());
        }
    }

}
