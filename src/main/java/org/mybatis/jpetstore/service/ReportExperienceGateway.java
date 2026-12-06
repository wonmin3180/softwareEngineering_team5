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

import java.util.Set;

/**
 * Backend 1 adapter contract. All methods use the same datasource and transaction
 * as ReportMapper. Implementations must not start REQUIRES_NEW transactions.
 */
public interface ReportExperienceGateway {

  /** Lock the experience row until transaction end; reject missing/non-owned rows. */
  void lockOwnedExperience(Long experienceId, String userId);

  /**
   * Under the row lock, verify a report-generatable state and all 12/28 distinct
   * answered positions. Return question IDs loaded from this experience's DB answers.
   * Never accept a client-supplied evidence whitelist.
   */
  Set<Long> requireCompleteAnswerIds(Long experienceId, String userId);

  /** Transition the locked experience to completed; throw if update fails. */
  void markCompleted(Long experienceId, String userId);
}
