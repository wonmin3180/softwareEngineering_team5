package org.mybatis.jpetstore.web.controllers;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.mybatis.jpetstore.domain.Item;
import org.mybatis.jpetstore.mapper.ExperienceMapper;
import org.mybatis.jpetstore.service.CatalogService;
import org.mybatis.jpetstore.service.ExperienceService;
import org.mybatis.jpetstore.web.controllers.AccountController.AccountSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/experience")
public class ExperienceController {

    private static final String[] DAY_TITLES = {
            "오늘 처음 네 집에 왔어",
            "오늘은 집에 늦게 온대",
            "오늘은 내가 평소랑 좀 달라",
            "봄", "여름", "가을", "겨울"
    };

    private static final TypeReference<List<String>> OPTION_LIST =
            new TypeReference<List<String>>() {};

    private final ExperienceService experienceService;
    private final ExperienceMapper experienceMapper;
    private final CatalogService catalogService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ExperienceController(ExperienceService experienceService,
                                ExperienceMapper experienceMapper, CatalogService catalogService) {
        this.experienceService = experienceService;
        this.experienceMapper = experienceMapper;
        this.catalogService = catalogService;
    }

    @GetMapping("/{id}")
    public String viewExperience(@PathVariable("id") long experienceId,
                                 HttpServletRequest request, HttpServletResponse response, Model model) {

        String viewUrl = request.getContextPath() + "/experience/" + experienceId;
        HttpSession session = request.getSession(false);
        AccountSession accountSession =
                session == null ? null : (AccountSession) session.getAttribute("accountBean");

        if (accountSession == null || !accountSession.isAuthenticated()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            model.addAttribute("returnUrl", viewUrl);
            return "experience/Login";
        }

        String username = accountSession.getAccount().getUsername();
        Map<String, Object> experience =
                experienceService.findOwnedExperience(experienceId, username);

        if (experience == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        int day = ((Number) experience.get("currentDay")).intValue();
        int questionNumber = ((Number) experience.get("questionNumber")).intValue();
        int totalDays = ((Number) experience.get("totalDays")).intValue();
        String status = (String) experience.get("status");

        List<Map<String, Object>> answeredQuestions =
                experienceMapper.findAnsweredQuestions(experienceId);
        boolean reportStage = "REPORT_PENDING".equals(status)
                || "REPORT_FAILED".equals(status)
                || "COMPLETED".equals(status);

        model.addAttribute("petName", experience.get("petName"));
        model.addAttribute("dayTitle", DAY_TITLES[day - 1]);
        model.addAttribute("currentDay", day);
        model.addAttribute("questionNumber", questionNumber);
        model.addAttribute("totalDays", totalDays);
        model.addAttribute("savedCount", answeredQuestions.size());
        model.addAttribute("dayComplete", "DAY_COMPLETE".equals(status) || reportStage);
        model.addAttribute("reportStage", reportStage);
        model.addAttribute("generationState", "");
        model.addAttribute("answerUrl", viewUrl + "/answer");

        Item item = catalogService.getItem((String) experience.get("itemId"));
        if (item != null && item.getProduct() != null) {
            model.addAttribute("categoryId", item.getProduct().getCategoryId());
            model.addAttribute("productId", item.getProduct().getProductId());
        }

        switch (status) {
            case "AWAITING_ANSWER":
                Map<String, Object> question =
                        requireQuestion(experienceId, day, questionNumber);

                model.addAttribute("questionId", question.get("questionId"));
                model.addAttribute("questionText", question.get("questionText"));
                model.addAttribute("answerType", question.get("answerType"));
                model.addAttribute("options", readOptions((String) question.get("optionsJson")));
                break;

            case "DAY_COMPLETE":
                List<String> dayAnswers = new ArrayList<>();
                for (Map<String, Object> answered : answeredQuestions) {
                    if (((Number) answered.get("dayNumber")).intValue() == day) {
                        dayAnswers.add((String) answered.get("answerText"));
                    }
                }

                model.addAttribute("dayAnswers", dayAnswers);
                model.addAttribute("questionId",
                        requireQuestion(experienceId, day, 4).get("questionId"));
                break;

            case "QUESTION_PENDING":
            case "REPORT_PENDING":
                model.addAttribute("generationState", status);
                model.addAttribute("statusUrl", viewUrl);
                break;

            case "QUESTION_FAILED":
            case "REPORT_FAILED":
                model.addAttribute("generationState", status);
                model.addAttribute("retryUrl", viewUrl + "/retry");
                model.addAttribute("questionId", status + "-" + day + "-" + questionNumber);
                break;

            case "COMPLETED":
                // 소래의 리포트 상세 조회와 연결할 때 reportUrl을 전달한다.
                break;

            default:
                throw new IllegalStateException("알 수 없는 체험 상태입니다: " + status);
        }

        return "experience/Question";
    }

    private Map<String, Object> requireQuestion(long experienceId, int day, int number) {
        Map<String, Object> question = experienceMapper.findQuestion(experienceId, day, number);
        if (question == null) {
            throw new IllegalStateException("현재 체험 상태에 해당하는 질문이 없습니다.");
        }
        return question;
    }

    private List<String> readOptions(String optionsJson) {
        try {
            return objectMapper.readValue(optionsJson, OPTION_LIST);
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw new IllegalStateException("저장된 선택지를 읽을 수 없습니다.", exception);
        }
    }
}