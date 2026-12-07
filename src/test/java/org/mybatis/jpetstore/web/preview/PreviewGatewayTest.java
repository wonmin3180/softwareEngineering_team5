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

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.domain.Account;
import org.mybatis.jpetstore.web.controllers.AccountController.AccountSession;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

class PreviewGatewayTest {
  private final MockHttpSession session = new MockHttpSession();

  private void login(String username) {
    Account account = new Account();
    account.setUsername(username);
    session.setAttribute("accountBean", new AccountSession(account, Collections.emptyList(), true));
  }

  private MockHttpServletRequest request(String method, String itemId) {
    MockHttpServletRequest request = new MockHttpServletRequest(method, "/experience/preview.jsp");
    request.setSession(session);
    if (itemId != null)
      request.addParameter("itemId", itemId);
    return request;
  }

  private MockHttpServletResponse open(MockHttpServletRequest request, boolean entry) throws Exception {
    MockHttpServletResponse response = new MockHttpServletResponse();
    PreviewGateway.open(request, response, entry);
    return response;
  }

  private void setupPreview(String itemId) throws Exception {
    MockHttpServletRequest setup = request("POST", itemId);
    setup.setRequestURI("/experience/setup.jsp");
    setup.addParameter("petName", "두부");
    setup.addParameter("monthlyBudget", "100000");
    setup.addParameter("totalDays", "3");
    setup.addParameter("absenceRange", "2to5");
    setup.addParameter("hasExistingPet", "false");
    MockHttpServletResponse response = new MockHttpServletResponse();
    PreviewGateway.setup(setup, response);
    assertThat(response.getStatus()).isEqualTo(303);
  }

  @Test
  void showsTheCatalogFishAndKeepsTheSharkInTheObservationCenter() throws Exception {
    assertThat(PreviewAnimal.find("EST-1").getSprite()).isEqualTo("angelfish");
    assertThat(PreviewAnimal.find("EST-4").getSprite()).isEqualTo("koi");
    assertThat(PreviewAnimal.find("EST-20").getSprite()).isEqualTo("goldfish");
    assertThat(PreviewAnimal.find("EST-3").getLabel()).isEqualTo("타이거샤크");
    login("guest-a");
    setupPreview("EST-3");
    MockHttpServletRequest shark = request("GET", "EST-3");
    open(shark, false);
    assertThat(shark.getAttribute("animalSprite")).isEqualTo("tiger-shark");
    assertThat(shark.getAttribute("sceneAction")).isEqualTo("SWIM");
    assertThat(shark.getAttribute("dayTitle")).isEqualTo("관찰창 너머 첫 만남");
    assertThat(shark.getAttribute("petName")).isEqualTo("두부");
    assertThat((String) shark.getAttribute("questionText")).contains("관찰").doesNotContain("두부", "금붕어");
  }

  @Test
  void allPreviewAnimalsKeepTheChosenNameOnTheLabelAndRestoreTheSameChoices() throws Exception {
    login("guest-a");
    for (PreviewAnimal animal : PreviewAnimal.catalogItems()) {
      String itemId = animal.getItemId();
      setupPreview(itemId);
      MockHttpServletRequest first = request("GET", itemId);
      MockHttpServletRequest resumed = request("GET", itemId);
      open(first, false);
      open(resumed, false);

      assertThat(first.getAttribute("petName")).isEqualTo("두부");
      assertThat((String) first.getAttribute("questionText")).as(itemId).doesNotContain("두부").endsWith("?");
      assertThat((List<?>) first.getAttribute("options")).hasSize(3);
      assertThat(resumed.getAttribute("questionText")).isEqualTo(first.getAttribute("questionText"));
      assertThat(resumed.getAttribute("options")).isEqualTo(first.getAttribute("options"));
    }
  }

  @Test
  void guestsAreSentToTheDefaultAccountPage() throws Exception {
    MockHttpServletRequest request = request("GET", "EST-20");
    MockHttpServletResponse response = open(request, false);
    assertThat(response.getStatus()).isEqualTo(302);
    assertThat(response.getRedirectedUrl()).endsWith("/account");
    assertThat(open(request("GET", null), true).getRedirectedUrl()).endsWith("/account");
    assertThat(open(request("POST", "EST-20"), false).getRedirectedUrl()).endsWith("/account");
  }

  @Test
  void rejectsUnknownItemsUnsupportedMethodsAndSubmissionsWithoutAnExperience() throws Exception {
    login("guest-a");
    assertThat(open(request("GET", "unknown"), false).getStatus()).isEqualTo(404);
    assertThat(open(request("DELETE", "EST-16"), false).getStatus()).isEqualTo(405);
    assertThat(open(request("POST", null), true).getStatus()).isEqualTo(405);
    assertThat(open(request("POST", "EST-16"), false).getStatus()).isEqualTo(409);
  }

  @Test
  void resumeListsAreScopedToLoggedInUserAndCatalogItem() throws Exception {
    login("guest-a");
    setupPreview("EST-16");
    setupPreview("EST-20");
    MockHttpServletRequest first = request("GET", "EST-16");
    open(first, false);
    MockHttpServletRequest submit = request("POST", "EST-16");
    submit.addParameter("questionId", first.getAttribute("questionId").toString());
    submit.addParameter("answer", ((List<?>) first.getAttribute("options")).get(0).toString());
    open(submit, false);

    MockHttpServletRequest fish = request("GET", "EST-20");
    open(fish, false);
    assertThat(fish.getAttribute("sceneAction")).isEqualTo("SWIM");
    assertThat(fish.getAttribute("questionId")).isNotEqualTo(first.getAttribute("questionId"));
    MockHttpServletRequest entry = request("GET", null);
    assertThat(open(entry, true).getForwardedUrl()).endsWith("/Entry.jsp");
    Map<?, ?> progress = (Map<?, ?>) entry.getAttribute("progressByItem");
    assertThat(progress.get("EST-16")).isEqualTo("1일차 · 2/4");
    assertThat(progress.get("EST-20")).isEqualTo("1일차 · 1/4");

    login("guest-b");
    MockHttpServletRequest otherEntry = request("GET", null);
    open(otherEntry, true);
    assertThat((Map<?, ?>) otherEntry.getAttribute("progressByItem")).isEmpty();
    assertThat(open(submit, false).getStatus()).isEqualTo(409);
    assertThat(open(request("GET", "EST-16"), false).getRedirectedUrl())
        .endsWith("/experience/setup.jsp?itemId=EST-16");
    setupPreview("EST-16");
    MockHttpServletRequest other = request("GET", "EST-16");
    open(other, false);
    assertThat(other.getAttribute("savedCount")).isEqualTo(0);
    assertThat(other.getAttribute("questionId")).isNotEqualTo(first.getAttribute("questionId"));
  }
}
