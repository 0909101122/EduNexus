package com.business.integration.service;

import com.business.integration.config.RecommendationConfig;
import com.business.integration.entity.StudentKnowledgeMastery;
import com.business.integration.enums.LearningBehavior;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.service.dto.BehaviorAnalysis;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnswerDurationServiceTest {

    private static final String STUDENT_ID = "stu-1";
    private static final String KNOWLEDGE_POINT_ID = "kp-1";
    private static final String SUBJECT_TYPE = "MATH";

    @Mock
    private AiService aiService;

    @Mock
    private QuestionMapper questionMapper;

    @Mock
    private StudentAnswerRecordMapper studentAnswerMapper;

    @Mock
    private Neo4jKnowledgePointRepository neo4jKpRepo;

    @Mock
    private StudentKnowledgeMasteryService masteryService;

    @Mock
    private RecommendationConfig recommendationConfig;

    @InjectMocks
    private AnswerDurationService answerDurationService;

    private StudentKnowledgeMastery defaultMastery;
    private RecommendationConfig.DurationConfig defaultDurationConfig;

    @BeforeEach
    void setUp() {
        defaultMastery = new StudentKnowledgeMastery();
        defaultMastery.setMasteryLevel(70);
        defaultDurationConfig = new RecommendationConfig.DurationConfig();
    }

    @Test
    void analyzeBehavior_flagsGuessing_whenDurationIsFarBelowBaseline() {
        when(masteryService.getMastery(STUDENT_ID, KNOWLEDGE_POINT_ID)).thenReturn(defaultMastery);
        when(recommendationConfig.getDurationConfig(anyString())).thenReturn(defaultDurationConfig);

        BehaviorAnalysis analysis = answerDurationService.analyzeBehavior(
            STUDENT_ID,
            KNOWLEDGE_POINT_ID,
            3,
            false,
            20,
            120,
            SUBJECT_TYPE
        );

        assertThat(analysis.getBehavior()).isEqualTo(LearningBehavior.GUESSING);
        assertThat(analysis.isInvalid()).isTrue();
        assertThat(analysis.getScoreDelta()).isEqualTo(RecommendationConfig.DELTA_GUESSING);
        assertThat(analysis.getTimeRatio()).isLessThan(RecommendationConfig.GUESSING_RATIO_THRESHOLD);
    }

    @Test
    void analyzeBehavior_detectsSlip_whenHighAbilityFailsQuickly() {
        StudentKnowledgeMastery mastery = new StudentKnowledgeMastery();
        mastery.setMasteryLevel(90);
        when(masteryService.getMastery(STUDENT_ID, KNOWLEDGE_POINT_ID)).thenReturn(mastery);
        when(recommendationConfig.getDurationConfig(anyString())).thenReturn(defaultDurationConfig);

        BehaviorAnalysis analysis = answerDurationService.analyzeBehavior(
            STUDENT_ID,
            KNOWLEDGE_POINT_ID,
            2,
            false,
            100,
            120,
            SUBJECT_TYPE
        );

        assertThat(analysis.getBehavior()).isEqualTo(LearningBehavior.SLIP);
        assertThat(analysis.isInvalid()).isFalse();
        assertThat(analysis.getScoreDelta()).isEqualTo(RecommendationConfig.DELTA_SLIP);
        assertThat(analysis.getDiffGap()).isGreaterThanOrEqualTo(RecommendationConfig.SLIP_DIFF_THRESHOLD);
    }

    @Test
    void analyzeBehavior_detectsAutomaticity_whenCorrectAndFast() {
        when(masteryService.getMastery(STUDENT_ID, KNOWLEDGE_POINT_ID)).thenReturn(defaultMastery);
        when(recommendationConfig.getDurationConfig(anyString())).thenReturn(defaultDurationConfig);

        BehaviorAnalysis analysis = answerDurationService.analyzeBehavior(
            STUDENT_ID,
            KNOWLEDGE_POINT_ID,
            3,
            true,
            60,
            120,
            SUBJECT_TYPE
        );

        assertThat(analysis.getBehavior()).isEqualTo(LearningBehavior.AUTOMATICITY);
        assertThat(analysis.isInvalid()).isFalse();
        assertThat(analysis.getScoreDelta()).isEqualTo(RecommendationConfig.DELTA_AUTOMATICITY);
        assertThat(analysis.getTimeRatio()).isEqualTo(0.5);
    }

    @Test
    void needsUrgentIntervention_triggersWhenWrongAndVerySlow() {
        boolean need = answerDurationService.needsUrgentIntervention(
            STUDENT_ID,
            KNOWLEDGE_POINT_ID,
            400,
            200,
            false
        );

        assertThat(need).isTrue();
    }

    @Test
    void needsUrgentIntervention_notTriggeredWhenCorrect() {
        boolean need = answerDurationService.needsUrgentIntervention(
            STUDENT_ID,
            KNOWLEDGE_POINT_ID,
            400,
            200,
            true
        );

        assertThat(need).isFalse();
    }
}

