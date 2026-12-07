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
package org.mybatis.jpetstore.web.preview;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.mybatis.jpetstore.ai.StubReportAiClient;
import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.dto.PreviousTurn;
import org.mybatis.jpetstore.dto.ReportGenerationContext;
import org.mybatis.jpetstore.service.CareMaterialCatalog;
import org.mybatis.jpetstore.service.CatalogService;
import org.mybatis.jpetstore.support.PetNameText;
import org.mybatis.jpetstore.web.AnimalPresentation;
import org.mybatis.jpetstore.web.ReportPresentation;
import org.mybatis.jpetstore.web.controllers.AccountController.AccountSession;
import org.springframework.web.context.support.WebApplicationContextUtils;

/** The demo store covers the sample catalog and belongs to one authenticated session. */
public final class PreviewGateway implements Serializable {
  private static final long serialVersionUID = 1L;
  private static final String KEY = PreviewGateway.class.getName();
  private final String username;
  private final Map<PreviewAnimal, PlayPreview> records = new HashMap<>();
  private final Map<PreviewAnimal, Map<String, String>> setups = new HashMap<>();

  private PreviewGateway(String username) {
    this.username = username;
  }

  public static void open(HttpServletRequest request, HttpServletResponse response, boolean entry)
      throws IOException, ServletException {
    response.setHeader("Cache-Control", "no-store");
    String method = request.getMethod();
    if (!"GET".equals(method) && !"HEAD".equals(method) && (entry || !"POST".equals(method))) {
      response.setHeader("Allow", entry ? "GET, HEAD" : "GET, HEAD, POST");
      response.sendError(405);
      return;
    }
    request.setCharacterEncoding("UTF-8");
    HttpSession session = request.getSession(false);
    AccountSession account = session == null ? null : (AccountSession) session.getAttribute("accountBean");
    String requestedItemId = request.getParameter("itemId");
    PreviewAnimal animal = PreviewAnimal.find(requestedItemId);
    if (account == null || !account.isAuthenticated()) {
      response.sendRedirect(response.encodeRedirectURL(request.getContextPath() + "/account"));
      return;
    }
    if (!entry && animal == null || entry && requestedItemId != null && animal == null) {
      response.sendError(404);
      return;
    }
    PlayPreview play;
    synchronized (session) {
      String username = account.getAccount().getUsername();
      PreviewGateway store = (PreviewGateway) session.getAttribute(KEY);
      if (store == null || !store.username.equals(username)) {
        store = new PreviewGateway(username);
        session.setAttribute(KEY, store);
      }
      if (entry) {
        Map<String, String> progress = new LinkedHashMap<>();
        Map<String, Boolean> completed = new LinkedHashMap<>();
        Map<String, String> petNames = new HashMap<>();
        List<PreviewAnimal> completedAnimals = new ArrayList<>();
        PreviewGateway currentStore = store;
        long now = System.currentTimeMillis();
        currentStore.records.forEach((item, record) -> {
          String position = record.position(now);
          if (position == null) {
            completed.put(item.getItemId(), true);
            completedAnimals.add(item);
          } else {
            progress.put(item.getItemId(), position);
          }
          Map<String, String> setup = currentStore.setups.get(item);
          if (setup != null && setup.get("petName") != null) {
            petNames.put(item.getItemId(), setup.get("petName"));
          }
        });
        completedAnimals.sort(
            Comparator.comparingLong((PreviewAnimal item) -> currentStore.records.get(item).completedAt()).reversed());
        request.setAttribute("completedItems", completed);
        request.setAttribute("animals", PreviewAnimal.catalogItems());
        request.setAttribute("progressByItem", progress);
        request.setAttribute("petNames", petNames);
        request.setAttribute("completedAnimals", completedAnimals);
        if (animal != null) {
          String position = progress.get(animal.getItemId());
          request.setAttribute("selectedAnimal", animal);
          request.setAttribute("selectedProgress", position);
          request.setAttribute("selectedCompleted", Boolean.TRUE.equals(completed.get(animal.getItemId())));
          request.setAttribute("selectedSetupUrl",
              request.getContextPath() + "/experience/setup.jsp?itemId=" + animal.getItemId());
          request.setAttribute("selectedResumeUrl",
              request.getContextPath() + "/experience/preview.jsp?itemId=" + animal.getItemId());
          request.setAttribute("selectedReportUrl",
              request.getContextPath() + "/experience/report.jsp?itemId=" + animal.getItemId());
        }
        play = null;
      } else {
        play = store.records.get(animal);
        if (play == null && !"POST".equals(method)) {
          Map<String, String> setup = store.setups.get(animal);
          if (setup == null) {
            response.sendRedirect(response
                .encodeRedirectURL(request.getContextPath() + "/experience/setup.jsp?itemId=" + animal.getItemId()));
            return;
          }
          play = new PlayPreview("7".equals(setup.get("totalDays")) ? 7 : 3, setup);
          store.records.put(animal, play);
        }
      }
    }
    if (entry) {
      request.getRequestDispatcher("/WEB-INF/jsp/experience/Entry.jsp").forward(request, response);
    } else if (play == null) {
      response.sendError(HttpServletResponse.SC_CONFLICT);
    } else {
      request.setAttribute("animal", animal);
      play.handle(request, response);
    }
  }

  /** Collects the front-end setup before creating the session preview. */
  public static void setup(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {
    response.setHeader("Cache-Control", "no-store");
    request.setCharacterEncoding("UTF-8");
    String method = request.getMethod();
    if (!"GET".equals(method) && !"POST".equals(method)) {
      response.setHeader("Allow", "GET, POST");
      response.sendError(405);
      return;
    }
    PreviewAnimal animal = PreviewAnimal.find(request.getParameter("itemId"));
    if (animal == null) {
      response.sendError(404);
      return;
    }
    HttpSession session = request.getSession(false);
    AccountSession account = session == null ? null : (AccountSession) session.getAttribute("accountBean");
    if (account == null || !account.isAuthenticated()) {
      response.sendRedirect(response.encodeRedirectURL(request.getContextPath() + "/account"));
      return;
    }
    if ("POST".equals(method)) {
      String name = request.getParameter("petName");
      String budget = request.getParameter("monthlyBudget");
      String duration = request.getParameter("totalDays");
      String outingTime = request.getParameter("absenceRange");
      String hasPet = request.getParameter("hasExistingPet");
      String existingPetType = request.getParameter("existingPetType");
      long amount;
      try {
        amount = Long.parseLong(budget == null ? "" : budget);
      } catch (NumberFormatException exception) {
        amount = 0;
      }
      boolean validName = name != null && !name.trim().isEmpty() && name.trim().length() <= 20;
      boolean validBudget = amount >= 1 && amount <= 100_000_000L;
      boolean validDuration = "3".equals(duration) || "7".equals(duration) && animal.isSeasonalCareAvailable();
      boolean validOuting = "under2".equals(outingTime) || "2to5".equals(outingTime) || "over5".equals(outingTime);
      boolean validHasPet = "true".equals(hasPet) || "false".equals(hasPet);
      boolean validExistingPet = "false".equals(hasPet)
          || (existingPetType != null && !existingPetType.trim().isEmpty() && existingPetType.trim().length() <= 40);
      if (!validName || !validBudget || !validDuration || !validOuting || !validHasPet || !validExistingPet) {
        if (!validName)
          request.setAttribute("nameError", "이름을 1~20자로 입력해 주세요.");
        if (!validBudget)
          request.setAttribute("budgetError", "월 예산을 1원 이상 1억원 이하로 입력해 주세요.");
        if (!validOuting)
          request.setAttribute("outingError", "외출 시간을 선택해 주세요.");
        if (!validDuration)
          request.setAttribute("durationError", "체험 기간을 선택해 주세요.");
        if (!validExistingPet)
          request.setAttribute("existingPetError", "기존 반려동물 종류를 입력해 주세요.");
        if (!validDuration || !validOuting || !validHasPet || !validExistingPet)
          request.setAttribute("setupError", "체험 기간과 나머지 항목을 확인해 주세요.");
        showSetup(request, response, animal);
        return;
      }
      synchronized (session) {
        String username = account.getAccount().getUsername();
        PreviewGateway store = (PreviewGateway) session.getAttribute(KEY);
        if (store == null || !store.username.equals(username)) {
          store = new PreviewGateway(username);
          session.setAttribute(KEY, store);
        }
        store.records.remove(animal);
        Map<String, String> values = new HashMap<>();
        values.put("petName", name.trim());
        values.put("monthlyBudget", Long.toString(amount));
        values.put("absenceRange", outingTime);
        values.put("hasExistingPet", hasPet);
        values.put("existingPetType", existingPetType == null ? "" : existingPetType.trim());
        values.put("totalDays", duration);
        store.setups.put(animal, values);
      }
      response.setStatus(HttpServletResponse.SC_SEE_OTHER);
      response.setHeader("Location",
          response.encodeURL(request.getContextPath() + "/experience/preview.jsp?itemId=" + animal.getItemId()));
      return;
    }
    showSetup(request, response, animal);
  }

  private static void showSetup(HttpServletRequest request, HttpServletResponse response, PreviewAnimal animal)
      throws ServletException, IOException {
    CatalogService catalog = WebApplicationContextUtils.getRequiredWebApplicationContext(request.getServletContext())
        .getBean(CatalogService.class);
    request.setAttribute("setupDescription",
        AnimalPresentation.setupDescription(catalog.getProduct(animal.getProductId())));
    request.setAttribute("animal", animal);
    request.setAttribute("startUrl", request.getContextPath() + "/experience/setup.jsp");
    request.getRequestDispatcher("/WEB-INF/jsp/experience/Setup.jsp").forward(request, response);
  }

  /** Shows the completed preview report owned by the signed-in member. */
  public static void report(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {
    response.setHeader("Cache-Control", "no-store");
    PreviewAnimal animal = PreviewAnimal.find(request.getParameter("itemId"));
    if (animal == null) {
      response.sendError(404);
      return;
    }
    HttpSession session = request.getSession(false);
    AccountSession account = session == null ? null : (AccountSession) session.getAttribute("accountBean");
    if (account == null || !account.isAuthenticated()) {
      response.sendRedirect(response.encodeRedirectURL(request.getContextPath() + "/account"));
      return;
    }
    synchronized (session) {
      PreviewGateway store = (PreviewGateway) session.getAttribute(KEY);
      String username = account.getAccount().getUsername();
      PlayPreview play = store == null || !store.username.equals(username) ? null : store.records.get(animal);
      if (play == null || play.position(System.currentTimeMillis()) != null) {
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
        return;
      }
      request.setAttribute("animal", animal);
      Map<String, String> setup = store.setups.get(animal);
      String petName = setup == null ? animal.getPetName() : setup.get("petName");
      List<PreviousTurn> turns = play.reportTurns();
      ReportGenerationContext context = new ReportGenerationContext();
      context.setTurns(turns);
      context.setPetName(petName);
      context.setTotalDays(play.totalDays());
      context.setCategoryId(animal.getCategoryId());
      context.setAnimalName(animal.getLabel());
      context.setItemId(animal.getItemId());
      CareMaterialCatalog catalog = new CareMaterialCatalog();
      context.setCareMaterials(
          context.getTotalDays() == 3 ? catalog.forDay(animal.getProductId(), animal.getCategoryId(), 3)
              : catalog.forProduct(animal.getProductId(), animal.getCategoryId()));
      GeneratedReport report = new StubReportAiClient().generateReport(context);
      ReportPresentation.model(report, turns, animal.getSprite()).forEach(request::setAttribute);
      request.setAttribute("duration", context.getTotalDays());
      request.setAttribute("setup", setup);
      request.setAttribute("petName", petName);
      request.setAttribute("withPetName", PetNameText.withPet(petName));
      request.setAttribute("reportId", animal.getItemId());
    }
    request.getRequestDispatcher("/WEB-INF/jsp/experience/Report.jsp").forward(request, response);
  }
}
