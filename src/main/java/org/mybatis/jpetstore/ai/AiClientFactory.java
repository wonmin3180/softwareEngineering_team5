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

public final class AiClientFactory {
  private AiClientFactory() {
  }

  public static ReportAiClient report() {
    if (!"true".equals(System.getenv("REPORT_OPENAI_ENABLED")))
      return new StubReportAiClient();
    OpenAiReportClient live = new OpenAiReportClient(OpenAiReportConfig.fromEnvironment(System.getenv()));
    return context -> {
      if (context.getCareMaterials().isEmpty())
        throw new IllegalArgumentException("검증된 돌봄 자료가 없습니다.");
      return live.generateReport(context);
    };
  }

  public static AiClient question() {
    if (!"true".equals(System.getenv("QUESTION_OPENAI_ENABLED")))
      return new StubAiClient();
    java.util.Map<String, String> env = new java.util.HashMap<>(System.getenv());
    env.put("REPORT_OPENAI_ENABLED", "true");
    return new OpenAiQuestionClient(OpenAiReportConfig.fromEnvironment(env));
  }
}
