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
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.mybatis.jpetstore.web.controllers.AccountController.AccountSession;

/** The demo store is bounded by the six catalog fixtures and belongs to one authenticated session. */
public final class PreviewGateway implements Serializable {
  private static final long serialVersionUID = 1L;
  private static final String KEY = PreviewGateway.class.getName();
  private final String username;
  private final Map<PreviewAnimal, PlayPreview> records = new EnumMap<>(PreviewAnimal.class);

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
    PreviewAnimal animal = PreviewAnimal.find(request.getParameter("itemId"));
    if (account == null || !account.isAuthenticated()) {
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      String destination = entry || animal == null ? "/experience/entry.jsp"
          : "/experience/preview.jsp?itemId=" + animal.getItemId();
      request.setAttribute("returnUrl", response.encodeURL(request.getContextPath() + destination));
      request.getRequestDispatcher("/WEB-INF/jsp/experience/Login.jsp").forward(request, response);
      return;
    }
    if (animal == null) {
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
        long now = System.currentTimeMillis();
        store.records.forEach((item, record) -> {
          String position = record.position(now);
          if (position == null) {
            completed.put(item.getItemId(), true);
          } else {
            progress.put(item.getItemId(), position);
          }
        });
        request.setAttribute("completedItems", completed);
        request.setAttribute("animals", PreviewAnimal.values());
        request.setAttribute("progressByItem", progress);
        play = null;
      } else {
        play = store.records.get(animal);
        if (play == null && !"POST".equals(method)) {
          play = new PlayPreview();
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
}
