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

  @Test
  void guestsSeeLoginAndKeepTheirItemForTheReturnTrip() throws Exception {
    MockHttpServletRequest request = request("GET", "EST-20");
    MockHttpServletResponse response = open(request, false);
    assertThat(response.getStatus()).isEqualTo(401);
    assertThat(response.getForwardedUrl()).endsWith("/Login.jsp");
    assertThat(request.getAttribute("returnUrl").toString()).endsWith("preview.jsp?itemId=EST-20");
    assertThat(open(request("GET", null), true).getStatus()).isEqualTo(401);
    assertThat(open(request("POST", "EST-20"), false).getStatus()).isEqualTo(401);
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
    MockHttpServletRequest first = request("GET", "EST-16");
    open(first, false);
    MockHttpServletRequest submit = request("POST", "EST-16");
    submit.addParameter("questionId", first.getAttribute("questionId").toString());
    submit.addParameter("answer", "이동장을 둔 자리");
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
    MockHttpServletRequest other = request("GET", "EST-16");
    open(other, false);
    assertThat(other.getAttribute("savedCount")).isEqualTo(0);
    assertThat(other.getAttribute("questionId")).isNotEqualTo(first.getAttribute("questionId"));
  }
}
