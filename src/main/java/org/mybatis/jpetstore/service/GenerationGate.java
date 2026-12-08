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
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Coalesces overlapping workflow calls within one application JVM, without DB locks. No expiry: a slow request must
 * finish before another may generate the same experience. Multi-server deployments need a shared lease/fencing
 * implementation instead.
 */
final class GenerationGate {
  private static final Set<String> ACTIVE = ConcurrentHashMap.newKeySet();

  private GenerationGate() {
  }

  static <T> T run(String key, T inProgress, Supplier<T> action) {
    if (!ACTIVE.add(key))
      return inProgress;
    try {
      return action.get();
    } finally {
      ACTIVE.remove(key);
    }
  }
}
