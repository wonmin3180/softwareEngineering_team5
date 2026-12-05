/*
 *    Copyright 2010-2026 the original author or authors.
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *       https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
package org.mybatis.jpetstore.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

public interface ExperienceMapper {

  int insertExperience(Map<String, Object> experience);

  Map<String, Object> findOwnedExperience(@Param("experienceId") long experienceId, @Param("userId") String userId);

  List<Map<String, Object>> findActiveExperiences(@Param("userId") String userId, @Param("itemId") String itemId);

  int insertQuestion(Map<String, Object> question);

  Map<String, Object> findQuestion(@Param("experienceId") long experienceId, @Param("dayNumber") int dayNumber,
      @Param("questionNumber") int questionNumber);

  Map<String, Object> findQuestionById(@Param("experienceId") long experienceId, @Param("questionId") long questionId);

  String findAnswer(@Param("questionId") long questionId);

  int insertAnswer(@Param("questionId") long questionId, @Param("answerText") String answerText);

  List<Map<String, Object>> findAnsweredQuestions(@Param("experienceId") long experienceId);

  int updateProgress(@Param("experienceId") long experienceId, @Param("expectedDay") int expectedDay,
      @Param("expectedQuestion") int expectedQuestion, @Param("expectedStatus") String expectedStatus,
      @Param("nextDay") int nextDay, @Param("nextQuestion") int nextQuestion, @Param("nextStatus") String nextStatus);

  int transitionProgress(Map<String, Object> transition);
}