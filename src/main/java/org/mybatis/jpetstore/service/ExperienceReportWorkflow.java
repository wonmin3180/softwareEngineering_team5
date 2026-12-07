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

import java.util.Map;

import javax.sql.DataSource;

import org.mybatis.jpetstore.domain.ExperienceReport;
import org.mybatis.jpetstore.dto.ReportGenerationRequest;
import org.mybatis.jpetstore.mapper.ExperienceMapper;
import org.mybatis.jpetstore.mapper.ReportMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/** Invoke after Backend 1 answer/move transaction has committed. */
public class ExperienceReportWorkflow {
  private final ExperienceMapper experiences;
  private final ReportMapper reports;
  private final ReportGenerationService generation;
  private final JdbcTemplate jdbc;
  private final TransactionTemplate transaction;

  public ExperienceReportWorkflow(ExperienceMapper experiences, ReportMapper reports,
      ReportGenerationService generation, DataSource source, PlatformTransactionManager manager) {
    this.experiences = experiences;
    this.reports = reports;
    this.generation = generation;
    jdbc = new JdbcTemplate(source);
    transaction = new TransactionTemplate(manager);
  }

  public ExperienceReport generateIfPending(long id, String user, boolean retry) {
    if (user == null || user.trim().isEmpty()) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    if (experiences.findOwnedExperience(id, user) == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    return GenerationGate.run("report:" + id, null, () -> generateExclusive(id, user, retry));
  }

  private ExperienceReport generateExclusive(long id, String user, boolean retry) {
    if (user == null || user.trim().isEmpty()) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    Map<String, Object> experience = experiences.findOwnedExperience(id, user);
    if (experience == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    if ("COMPLETED".equals(experience.get("status"))) {
      return reports.findByExperienceIdAndUserId(id, user);
    }
    boolean pending = "REPORT_PENDING".equals(experience.get("status"));
    boolean failed = "REPORT_FAILED".equals(experience.get("status"));
    if (!pending && !(retry && failed)) {
      if (retry) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, "리포트 재시도 가능한 상태가 아닙니다.");
      }
      return null;
    }
    ReportGenerationRequest request = new ReportGenerationRequest();
    request.setExperienceId(id);
    request.setLoginUserId(user);
    try {
      return generation.generateAndSaveReport(request);
    } catch (RuntimeException error) {
      transaction.execute(status -> jdbc.update(
          "UPDATE experience SET status='REPORT_FAILED' WHERE experience_id=? AND user_id=? "
              + "AND status IN ('REPORT_PENDING','REPORT_FAILED') "
              + "AND NOT EXISTS (SELECT 1 FROM experience_report r WHERE r.experience_id=experience.experience_id)",
          id, user));
      throw error;
    }
  }
}
