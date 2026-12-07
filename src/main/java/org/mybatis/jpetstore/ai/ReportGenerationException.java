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
package org.mybatis.jpetstore.ai;

/** Stable internal error code for Backend 1's REPORT_FAILED / retry flow. */
public class ReportGenerationException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public enum Code {
    AI_TIMEOUT, AI_UNAVAILABLE, AI_INVALID_RESPONSE
  }

  private final Code code;

  public ReportGenerationException(Code code, String message) {
    super(message);
    this.code = java.util.Objects.requireNonNull(code);
  }

  public ReportGenerationException(Code code, String message, Throwable cause) {
    super(message, cause);
    this.code = java.util.Objects.requireNonNull(code);
  }

  public Code getCode() {
    return code;
  }
}
