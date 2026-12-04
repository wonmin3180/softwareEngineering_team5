package org.mybatis.jpetstore.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

public interface ExperienceMapper {

    int insertExperience(Map<String, Object> experience);

    Map<String, Object> findOwnedExperience(
            @Param("experienceId") long experienceId,
            @Param("userId") String userId);

    List<Map<String, Object>> findActiveExperiences(
            @Param("userId") String userId,
            @Param("itemId") String itemId);

    int insertQuestion(Map<String, Object> question);

    Map<String, Object> findQuestion(
            @Param("experienceId") long experienceId,
            @Param("dayNumber") int dayNumber,
            @Param("questionNumber") int questionNumber);

    int insertAnswer(
            @Param("questionId") long questionId,
            @Param("answerText") String answerText);

    List<Map<String, Object>> findAnsweredQuestions(
            @Param("experienceId") long experienceId);

    int updateProgress(
            @Param("experienceId") long experienceId,
            @Param("expectedDay") int expectedDay,
            @Param("expectedQuestion") int expectedQuestion,
            @Param("expectedStatus") String expectedStatus,
            @Param("nextDay") int nextDay,
            @Param("nextQuestion") int nextQuestion,
            @Param("nextStatus") String nextStatus);
}
