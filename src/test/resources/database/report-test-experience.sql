--
--    Copyright 2010-2026 the original author or authors.
--
--    Licensed under the Apache License, Version 2.0 (the "License");
--    you may not use this file except in compliance with the License.
--    You may obtain a copy of the License at
--
--       https://www.apache.org/licenses/LICENSE-2.0
--
--    Unless required by applicable law or agreed to in writing, software
--    distributed under the License is distributed on an "AS IS" BASIS,
--    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
--    See the License for the specific language governing permissions and
--    limitations under the License.
--

-- 리포트 Mapper 테스트에만 사용하는 최소 체험 테이블.
-- 백1의 실제 체험 스키마를 대체하지 않는다.

CREATE TABLE experience (
                            experience_id BIGINT PRIMARY KEY,
                            user_id VARCHAR(80) NOT NULL
);

INSERT INTO experience (experience_id, user_id)
VALUES (1, 'owner');

INSERT INTO experience (experience_id, user_id)
VALUES (2, 'owner');

INSERT INTO experience (experience_id, user_id)
VALUES (3, 'other');
