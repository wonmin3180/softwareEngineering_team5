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

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.jpetstore.domain.ExperienceReport;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

class ReportMapperTest {

  private EmbeddedDatabase database;
  private ReportMapper mapper;
  private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void setUp() throws Exception {
    database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.HSQL)
        .setScriptEncoding("UTF-8").addScript("database/report-test-experience.sql")
        .addScript("database/experience-report-schema.sql").build();

    jdbcTemplate = new JdbcTemplate(database);

    SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();
    factoryBean.setDataSource(database);
    factoryBean.setMapperLocations(new ClassPathResource("org/mybatis/jpetstore/mapper/ReportMapper.xml"));

    SqlSessionFactory factory = factoryBean.getObject();
    assertNotNull(factory);

    SqlSessionTemplate template = new SqlSessionTemplate(factory);
    mapper = template.getMapper(ReportMapper.class);
  }

  @AfterEach
  void tearDown() {
    if (database != null) {
      database.shutdown();
    }
  }

  @Test
  void insertsAndReadsReport() {
    ExperienceReport report = reportFor(1L);

    assertEquals(1, mapper.insertReport(report));
    assertNotNull(report.getReportId());

    ExperienceReport saved = mapper.findByReportIdAndUserId(report.getReportId(), "owner");

    assertNotNull(saved);
    assertEquals(1L, saved.getExperienceId().longValue());
    assertEquals(report.getPreparedPointsJson(), saved.getPreparedPointsJson());
    assertEquals(report.getImprovementPointsJson(), saved.getImprovementPointsJson());
    assertNotNull(saved.getCreatedAt());

    ExperienceReport byExperience = mapper.findByExperienceIdAndUserId(1L, "owner");

    assertNotNull(byExperience);
    assertEquals(saved.getReportId(), byExperience.getReportId());
  }

  @Test
  void doesNotReturnAnotherUsersReport() {
    ExperienceReport report = reportFor(1L);
    mapper.insertReport(report);

    assertNull(mapper.findByReportIdAndUserId(report.getReportId(), "other"));
    assertNull(mapper.findByExperienceIdAndUserId(1L, "other"));
    assertTrue(mapper.findAllByUserId("other").isEmpty());
  }

  @Test
  void rejectsSecondReportForSameExperience() {
    mapper.insertReport(reportFor(1L));

    assertThrows(DataIntegrityViolationException.class, () -> mapper.insertReport(reportFor(1L)));

    assertEquals(1, mapper.findAllByUserId("owner").size());
  }

  @Test
  void rejectsReportForMissingExperience() {
    assertThrows(DataIntegrityViolationException.class, () -> mapper.insertReport(reportFor(999L)));
  }

  @Test
  void returnsOnlyOwnersReportsNewestFirst() {
    ExperienceReport older = reportFor(1L);
    ExperienceReport newer = reportFor(2L);

    mapper.insertReport(older);
    mapper.insertReport(newer);
    mapper.insertReport(reportFor(3L));

    jdbcTemplate.update(
        "UPDATE experience_report " + "SET created_at = TIMESTAMP '2026-01-01 10:00:00' " + "WHERE report_id = ?",
        older.getReportId());

    jdbcTemplate.update(
        "UPDATE experience_report " + "SET created_at = TIMESTAMP '2026-01-02 10:00:00' " + "WHERE report_id = ?",
        newer.getReportId());

    List<ExperienceReport> reports = mapper.findAllByUserId("owner");

    assertEquals(2, reports.size());
    assertEquals(newer.getReportId(), reports.get(0).getReportId());
    assertEquals(older.getReportId(), reports.get(1).getReportId());
  }

  private ExperienceReport reportFor(Long experienceId) {
    ExperienceReport report = new ExperienceReport();
    report.setExperienceId(experienceId);
    report.setPreparedPointsJson("[{\"description\":\"생활 공간 준비\"," + "\"evidenceQuestionIds\":[101]}]");
    report.setImprovementPointsJson("[{\"description\":\"돌봄 대안 확인\"," + "\"checkQuestion\":\"도움을 받을 사람을 정했나요?\","
        + "\"evidenceQuestionIds\":[102]}]");
    return report;
  }
}
