package org.mybatis.jpetstore.service;

import org.mybatis.jpetstore.mapper.ExperienceMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ExperienceService {

    private final ExperienceMapper experienceMapper;
    private final CatalogService catalogService;

    public ExperienceService(ExperienceMapper experienceMapper, CatalogService catalogService) {
        this.catalogService = catalogService;
        this.experienceMapper = experienceMapper;
    }

    public long start(String userId, String itemId, int totalDays,
                      Integer monthlyBudget, String absenceRange, Boolean hasExistingPet,
                      String existingPetType, String petName, Set<Integer> allowedTotalDays,
                      Set<String> allowedAbsenceRanges) {

        requireUser(userId);

        if (itemId == null || catalogService.getItem(itemId) == null) {
            throw new IllegalArgumentException("존재하지 않는 상품 항목입니다.");
        }

        OptionalLong active = findActiveExperienceId(userId, itemId);
        if (active.isPresent()) {
            return active.getAsLong();
        }

        if ((totalDays != 3 && totalDays != 7)
                || !allowedTotalDays.contains(totalDays)) {
            throw new IllegalArgumentException("선택할 수 없는 체험 기간입니다.");
        }
        if (monthlyBudget == null || monthlyBudget < 0) {
            throw new IllegalArgumentException("월 돌봄 예산을 0원 이상 입력해 주세요.");
        }
        if (absenceRange == null || !allowedAbsenceRanges.contains(absenceRange)) {
            throw new IllegalArgumentException("외출 시간 구간을 선택해 주세요.");
        }
        if (hasExistingPet == null) {
            throw new IllegalArgumentException("기존 반려동물 유무를 선택해 주세요.");
        }

        String name = requiredText(petName, 50, "체험 동물 이름");
        String petType = hasExistingPet
                ? requiredText(existingPetType, 100, "기존 반려동물 종류")
                : null;

        Map<String, Object> experience = new HashMap<>();
        experience.put("userId", userId);
        experience.put("itemId", itemId);
        experience.put("totalDays", totalDays);
        experience.put("monthlyBudget", monthlyBudget);
        experience.put("absenceRange", absenceRange);
        experience.put("hasExistingPet", hasExistingPet);
        experience.put("existingPetType", petType);
        experience.put("petName", name);

        try {
            experienceMapper.insertExperience(experience);
            return ((Number) experience.get("experienceId")).longValue();
        } catch (DuplicateKeyException exception) {
            // 동시에 시작한 다른 요청이 먼저 생성했다면 그 체험으로 연결한다.
            OptionalLong existing = findActiveExperienceId(userId, itemId);
            if (existing.isPresent()) {
                return existing.getAsLong();
            }
            throw exception;
        }
    }

    public OptionalLong findActiveExperienceId(String userId, String itemId) {
        requireUser(userId);
        if (itemId == null || itemId.trim().isEmpty()) {
            throw new IllegalArgumentException("상품 항목 ID가 필요합니다.");
        }

        List<Map<String, Object>> active =
                experienceMapper.findActiveExperiences(userId, itemId);

        if (active.isEmpty()) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(
                ((Number) active.get(0).get("experienceId")).longValue());
    }

    public List<Map<String, Object>> listActiveExperiences(String userId) {
        requireUser(userId);
        return experienceMapper.findActiveExperiences(userId, null);
    }

    public Map<String, Object> findOwnedExperience(long experienceId, String userId) {
        requireUser(userId);
        return experienceMapper.findOwnedExperience(experienceId, userId);
    }

    private void requireUser(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("로그인이 필요합니다.");
        }
    }

    private String requiredText(String value, int maxLength, String label) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty() || trimmed.length() > maxLength) {
            throw new IllegalArgumentException(
                    label + "은(는) 1~" + maxLength + "자로 입력해 주세요.");
        }
        return trimmed;
    }
}
