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
package org.mybatis.jpetstore.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

import org.mybatis.jpetstore.mapper.ExperienceMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class ExperienceService {

  private static final int INITIAL_TOTAL_DAYS = 3;

  private final ExperienceMapper experienceMapper;
  private final CatalogService catalogService;

  public ExperienceService(ExperienceMapper experienceMapper, CatalogService catalogService) {
    this.experienceMapper = experienceMapper;
    this.catalogService = catalogService;
  }

  public long start(String userId, String itemId, Integer monthlyBudget, String absenceRange, Boolean hasExistingPet,
      String existingPetType, String petName) {

    requireUser(userId);

    String normalizedItemId = requiredText(itemId, 10, "상품 항목 ID");

    // 품절 여부는 검사하지 않는다.
    if (catalogService.getItem(normalizedItemId) == null) {
      throw new IllegalArgumentException("존재하지 않는 상품 항목입니다.");
    }

    // 같은 회원과 상품의 미완료 체험이 있으면 이어한다.
    // 새로 전달된 설정으로 기존 체험을 덮어쓰지 않는다.
    OptionalLong active = findActiveExperienceId(userId, normalizedItemId);

    if (active.isPresent()) {
      return active.getAsLong();
    }

    if (monthlyBudget == null || monthlyBudget < 0) {
      throw new IllegalArgumentException("월 돌봄 예산을 0원 이상 입력해 주세요.");
    }

    String absenceHours = validateAbsenceHours(absenceRange);

    if (hasExistingPet == null) {
      throw new IllegalArgumentException("기존 반려동물 유무를 선택해 주세요.");
    }

    String name = requiredText(petName, 50, "체험 동물 이름");
    String petType = hasExistingPet ? requiredText(existingPetType, 100, "기존 반려동물 종류") : null;

    Map<String, Object> experience = new HashMap<>();
    experience.put("userId", userId);
    experience.put("itemId", normalizedItemId);
    experience.put("totalDays", INITIAL_TOTAL_DAYS);
    experience.put("monthlyBudget", monthlyBudget);
    experience.put("absenceRange", absenceHours);
    experience.put("hasExistingPet", hasExistingPet);
    experience.put("existingPetType", petType);
    experience.put("petName", name);

    try {
      experienceMapper.insertExperience(experience);
      return ((Number) experience.get("experienceId")).longValue();

    } catch (DuplicateKeyException exception) {
      // 동시에 같은 체험을 시작한 요청이 먼저 저장했다면
      // 새로 만들지 않고 해당 체험 ID를 반환한다.
      OptionalLong existing = findActiveExperienceId(userId, normalizedItemId);

      if (existing.isPresent()) {
        return existing.getAsLong();
      }

      throw exception;
    }
  }

  public OptionalLong findActiveExperienceId(String userId, String itemId) {

    requireUser(userId);

    String normalizedItemId = requiredText(itemId, 10, "상품 항목 ID");

    List<Map<String, Object>> active = experienceMapper.findActiveExperiences(userId, normalizedItemId);

    if (active.isEmpty()) {
      return OptionalLong.empty();
    }

    return OptionalLong.of(((Number) active.get(0).get("experienceId")).longValue());
  }

  public List<Map<String, Object>> listActiveExperiences(String userId) {
    requireUser(userId);
    return experienceMapper.findActiveExperiences(userId, null);
  }

  public Map<String, Object> findOwnedExperience(long experienceId, String userId) {
    requireUser(userId);
    return experienceMapper.findOwnedExperience(experienceId, userId);
  }

  private String validateAbsenceHours(String value) {
    String trimmed = value == null ? "" : value.trim();

    // 정수와 소수를 허용한다. 예: 8, 8.5
    // 기존 absence_range VARCHAR(30)의 길이도 확인한다.
    if (trimmed.isEmpty() || trimmed.length() > 30 || !trimmed.matches("[0-9]+(\\.[0-9]+)?")) {
      throw new IllegalArgumentException("하루 외출 시간을 0~24 사이의 숫자로 입력해 주세요.");
    }

    BigDecimal hours = new BigDecimal(trimmed);

    if (hours.compareTo(BigDecimal.ZERO) < 0 || hours.compareTo(BigDecimal.valueOf(24)) > 0) {
      throw new IllegalArgumentException("하루 외출 시간은 0~24시간 사이여야 합니다.");
    }

    return hours.stripTrailingZeros().toPlainString();
  }

  private void requireUser(String userId) {
    if (userId == null || userId.trim().isEmpty()) {
      throw new IllegalArgumentException("로그인이 필요합니다.");
    }
  }

  private String requiredText(String value, int maxLength, String label) {

    String trimmed = value == null ? "" : value.trim();

    if (trimmed.isEmpty() || trimmed.length() > maxLength) {
      throw new IllegalArgumentException(label + "은(는) 1~" + maxLength + "자로 입력해 주세요.");
    }

    return trimmed;
  }
}