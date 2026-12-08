# 백엔드 2 생성 API 계약 (구현 초안)

## 사용 범위
현재는 Java 서비스 간 호출이다. HTTP 생성 API는 추가하지 않았다.
기존 백1 POST /experience/{id}/answer 및 POST /experience/{id}/retry에서 호출한다.
회원 ID는 로그인 세션에서 얻는다. 리포트 생성 결과를 브라우저 요청으로 받지 않는다.

## 호출 순서
1. 백1이 답변 저장/진행도 갱신 트랜잭션을 커밋한다.
2. 마지막 문항이면 ReportGenerationService.generateAndSaveReport(request)를 호출한다.
3. 이미 본인 리포트가 있으면 AI 호출 없이 반환한다.
4. ReportContextProvider가 소유권과 생성 가능 상태를 확인하고 DB 문답/설정 스냅샷을 제공한다.
5. 서비스가 12/28개 문항의 위치, ID 중복, 필수 설정을 확인한다.
6. ReportAiClient가 GeneratedReport를 반환한다.
7. 응답 형식과 스냅샷의 답변 근거 ID를 검사한다.
8. ReportService가 짧은 트랜잭션에서 체험 행 잠금, 현재 소유권/제출 완료 상태 재확인,
   기존 리포트 확인, 저장과 완료 전환을 수행한다.

AI 호출 시 상위 트랜잭션이 활성 상태면 거부한다. @Transactional 메서드 안에서 호출하지 않는다.
현재 상태/설정 변경과 동시 작업 제어는 백1 어댑터가 맡는다.
제출 후 답변과 설정이 불변이라는 현재 체험 모델을 전제로 한다.
완료 후 기간 연장/답변 수정은 아직 구현하지 않았다.

## 생성 입력
ReportGenerationRequest:
- experienceId: 체험 ID
- loginUserId: 인증 세션의 회원 ID

ReportGenerationContext (서버 전용):
- experienceId, itemId, animalName, petName, totalDays
- monthlyBudget, absenceRange, hasExistingPet, existingPetType
- turns: 모든 제출 문답 (PreviousTurn). 목록 순서는 자유지만 일차/문항 위치는 유일해야 한다.
- careMaterials: 확인한 종별 자료 (CareMaterial)

CareMaterial:
materialId, speciesKey, topic, season, content,
organization, documentTitle, url, checkedAt.
외부 사이트 자료는 아직 수집하지 않았다. 출처를 꾸며 채운 샘플은 없다.
Stub은 돌봄 정보를 판단하지 않으므로 빈 자료 목록을 허용한다.
실제 AI 어댑터 연결 전에 출처 검증/자료 부족 처리/사계절 자료 판정을 구현해야 한다.

## 응답
ExperienceReport:
reportId, experienceId, preparedPointsJson, improvementPointsJson, createdAt.
화면은 ReportService.getReportContent(reportId, loginUserId)로 항목 목록을 복원할 수 있다.
동물 이미지/이름과 사용자 체험 정보는 별도로 조회해 화면 모델에 붙인다.

## 오류와 재시도
- ReportGenerationException.Code.AI_TIMEOUT: 응답 시간 초과
- AI_UNAVAILABLE: AI 호출 실패
- AI_INVALID_RESPONSE: 빈 리포트, 잘못된 항목/근거
- IllegalArgumentException: 요청 또는 체험 스냅샷 오류. 무조건 AI 재시도하지 않는다.
- DB 저장/완료 처리 예외: 저장 트랜잭션이 롤백된다.

백1이 오류를 받아 REPORT_FAILED 상태를 별도 짧은 트랜잭션으로 기록한다.
이미 다른 요청이 완료한 체험을 실패 상태로 덮어쓰지 않도록 상태 조건을 확인한다.
이 서비스는 실패 상태를 임의로 바꾸지 않으며, 실패한 답변을 재저장하지 않는다.
상태 조회는 GET /experience/{id}, 재시도는 POST /experience/{id}/retry를 유지한다.
기존 화면의 questionId와 생성 단계 식별 값 매핑은 백1에서 결정한다.

## 개발용 고정 응답
StubReportAiClient 기본 모드는 SUCCESS.
TIMEOUT, INVALID_RESPONSE 모드는 생성 실패 테스트용이다.
실제 판단으로 오인하지 않도록 [테스트 리포트]를 표시하며 마지막 문항의 사용자 답변과 ID를 사용한다.
이 클라이언트는 실제 AI, 입양 적합성 평가 또는 돌봄 자료 분석 구현이 아니다.

## Spring 연결
백1 구현이 없으므로 서비스 자동 등록은 아직 하지 않았다.
필요한 실제 빈:
- ReportExperienceGateway: 잠금/소유권/전체 문답 완료 확인/완료 변경
- ReportContextProvider: 소유권을 확인한 설정/문답/자료 조회
- ReportService(reportMapper, gateway, transactionManager)
- ReportGenerationService(reportMapper, contextProvider, reportAiClient, reportService)

실제 앱은 백1 체험 스키마 생성 뒤 experience-report-schema.sql을 실행해야 한다.
테스트 전용 체험 테이블을 운영 설정에 등록하지 않는다.
ReportController/JSP, 로컬 AI 호출 설정은 별도 후속 작업이다.

## 백1 feat/kwm 연동 (2026-12-06)
ae526a6 코드를 현재 브랜치에 --no-commit --no-ff로 병합했다. 병합 커밋은 아직 없다.
DatabaseReportAdapter가 백1 실제 테이블에서 소유권/완료 문답/상품명을 조회한다.
스냅샷 조회 잠금은 AI 호출 전에 해제하고, 저장 시 같은 DataSource에서 다시 잠근다.
ExperienceReportWorkflow가 답변 또는 finish 트랜잭션 커밋 후 리포트를 생성한다.
3일차 finish 및 7일차 마지막 답변에서 실행하고, extend는 리포트를 만들지 않는다.
실패 시 답변을 보존하고 REPORT_FAILED로 변경한다. 완료된 상태는 덮어쓰지 않는다.
POST /experience/{id}/retry는 세션 소유권 및 리포트 상태를 검사해 재생성한다.
질문 생성 재시도는 아직 연결하지 않았으므로 QUESTION_FAILED는 409를 반환한다.
COMPLETED 화면에 reportUrl을 제공하고 GET /reports/{id}에서 본인 리포트를 조회한다.
Report.jsp는 최소 조회 화면이며 브라우저 디자인 검증은 후속 작업이다.

applicationContext.xml에 실제 스키마/어댑터/서비스 빈을 등록했다.
reportAiClient는 StubReportAiClient로 고정돼 있다. 환경변수에 API 키가 있어도 유료 호출하지 않는다.
자료 출처 검증과 모델 검토가 끝나고 유료 테스트를 승인받기 전에는 OpenAiReportClient로 교체하지 않는다.

백1 질문 ID 기본값이 0부터 생성되어 양수 ID 계약과 충돌했으므로 새 DB는 START WITH 1로 맞췄다.
기존 영구 DB의 ID=0 문답은 이 DDL 변경만으로 복구되지 않는다.
데이터 보존이 필요한 환경은 질문/답변 FK를 함께 옮기는 별도 마이그레이션이 필요하다.
현재 앱은 시작 시 초기화하는 내장 HSQL 설정이다.

남은 작업:
- 첫 질문/다음 질문 생성·저장·QUESTION_FAILED 재시도 연결
- Setup.jsp 존재 및 프런트 설정 화면 연결 확인 (백1 컨트롤러는 experience/Setup을 반환)
- 실제 브라우저의 체험 시작→문답→리포트 전체 흐름 검증
- 종별 검증 자료 제공, OpenAI 모델 확정 및 승인된 소량 유료 품질 테스트
- 동시 생성의 중복 AI 호출 억제(현재 저장은 한 건으로 수렴하지만 생성 호출은 중복 가능)
- 검토 후 명시적 요청을 받아 병합 커밋·푸시
최종 검증: 전체 184개 테스트 통과(백1 실제 DB 연동 신규 7개 포함), 실패/오류/건너뜀 0. Maven offline package 및 WAR 생성 성공. 유료 호출·커밋·푸시 없음. Setup.jsp 부재 확인; 전체 브라우저 흐름은 아직 미검증.

## 후속 질문 흐름 연결
이 절은 위의 Setup/질문 미연결 항목을 대체한다.
Setup.jsp를 추가하고 기존 체험 CSS를 재사용했다. 입력값/오류는 escape하여 출력한다.
ExperienceQuestionWorkflow가 첫 질문, 다음 문항, 다음 날 및 7일 연장 질문을 생성한다.
로그인 소유권 확인 → 이전 제출 문답 로드 → 트랜잭션 밖 Stub 호출 →
짧은 잠금 트랜잭션에서 현재 위치/상태 재확인 → 질문 저장/답변 대기 상태 전환 순서다.
실패는 해당 일차·문항이 아직 생성 대기인 경우에만 QUESTION_FAILED로 바꾼다.
POST retry는 현재 서버 상태에 따라 질문/리포트 생성으로 분기한다.
이미 제공한 질문이나 완료한 리포트 재시도는 중복 저장하지 않는다.
GET 조회는 생성하지 않는다. 프로세스 중단으로 PENDING에 남은 경우 같은 start/answer 또는 retry POST로 복구 가능하다.
실제 질문 AI는 아직 Stub이며, API 키를 읽거나 유료 호출하지 않는다.
3일·7일 전체 서비스 흐름, 답변 중복 재전송, 질문 실패/재시도 및 소유권 검사를 추가했다.
MockMvc 검증은 JSP 실제 렌더링과 다르다. 웹 컨테이너에서 화면·JS 확인은 남아 있다.
질문 흐름 최종 검증: 전체 188개 테스트 통과(통합 11개 포함), 실패/오류/건너뜀 0. Maven offline package/WAR 빌드 성공. MockMvc로 설정·시작·질문 조회·비로그인 재시도를 확인했다. 실제 브라우저 렌더링은 로컬 웹 컨테이너 미준비로 미검증. 유료 호출·커밋·푸시 없음.

## 최종 연결 및 화면 검증
이 절은 이전의 실제 질문 어댑터/자료/모델/브라우저 미완료 기록을 대체한다.
질문·리포트 OpenAI HTTP 어댑터, 분리 프롬프트와 JSON Schema, 종별 돌봄 자료 선택을 연결했다. 기본값은 모두 Stub이며 실제 호출은 명시적 활성화가 필요하다.
설정 및 자료 범위는 docs/backend2-openai-preparation.md 참고.
필수 자동 테스트 15개와 WAR 빌드 성공. 전체 테스트 재실행 없음.
로컬 Tomcat + headless Chrome으로 로그인→설정→3일 12문답→종료→리포트 확인 완료(JS 오류 0). 3일 종료/7일 연장 버튼과 form 구조를 수정했다.
실제 유료 API 호출·커밋·푸시 없음. 승인 후 소량 실제 응답 검증, 운영 영구 DB 및 동시 AI 호출 비용 억제는 별도 남은 항목이다.
