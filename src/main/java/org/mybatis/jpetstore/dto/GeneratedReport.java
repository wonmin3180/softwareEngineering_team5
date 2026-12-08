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
package org.mybatis.jpetstore.dto;

import java.util.ArrayList;
import java.util.List;

public class GeneratedReport {

  private List<ReportFinding> preparedPoints = new ArrayList<>();
  private List<ReportFinding> improvementPoints = new ArrayList<>();

  public List<ReportFinding> getPreparedPoints() {
    return preparedPoints;
  }

  public void setPreparedPoints(List<ReportFinding> preparedPoints) {
    this.preparedPoints = preparedPoints == null ? new ArrayList<>() : new ArrayList<>(preparedPoints);
  }

  public List<ReportFinding> getImprovementPoints() {
    return improvementPoints;
  }

  public void setImprovementPoints(List<ReportFinding> improvementPoints) {
    this.improvementPoints = improvementPoints == null ? new ArrayList<>() : new ArrayList<>(improvementPoints);
  }
}