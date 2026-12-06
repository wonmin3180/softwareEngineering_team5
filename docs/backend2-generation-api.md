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
