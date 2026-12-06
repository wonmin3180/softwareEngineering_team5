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
package org.mybatis.jpetstore.web.controllers;
import javax.servlet.http.HttpServletRequest;
import org.mybatis.jpetstore.dto.GeneratedReport;
import org.mybatis.jpetstore.service.ReportService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class ReportController {
  private final ReportService reports;
  public ReportController(ReportService reports) { this.reports = reports; }
  @GetMapping("/reports/{id}")
  public String view(@PathVariable("id") Long id, HttpServletRequest request, Model model) {
    Object value = request.getSession(false) == null ? null : request.getSession(false).getAttribute("accountBean");
    if (!(value instanceof AccountController.AccountSession)
        || !((AccountController.AccountSession) value).isAuthenticated()) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    GeneratedReport report = reports.getReportContent(id,
        ((AccountController.AccountSession) value).getAccount().getUsername());
    if (report == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    model.addAttribute("report", report);
    return "experience/Report";
  }
}
