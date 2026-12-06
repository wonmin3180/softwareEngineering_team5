# 백엔드 2 리포트 서비스 연동

## 구현된 범위
- ReportService: 생성 결과 검증, JSON 변환, 저장, 소유자 기준 목록/상세 조회.
- 리포트 저장과 체험 완료 전환은 TransactionTemplate의 동일 트랜잭션에서 처리.
- 체험 행을 잠근 뒤 기존 리포트를 확인하므로 재시도는 기존 한 건을 반환.
- AI 호출은 이 서비스 호출 **전에** 수행한다. 현재 실제 AI 생성/HTTP Controller는 미연결이다.
- ExperienceReport와 ReportMapper를 src/test/java에서 src/main/java로 이동했다.

## 백엔드 1 구현 계약
ReportExperienceGateway 구현체를 제공한다.
1. lockOwnedExperience: 체험 존재/소유권 확인과 SELECT ... FOR UPDATE 잠금.
2. requireCompleteAnswerIds: 생성 가능 상태와 3일/7일 각각 12/28개 문항의 제출 완료를 DB에서 확인.
   단순 개수뿐 아니라 일차·문항 위치가 빠짐없이 존재하는지 검사한다.
   이 체험의 제출된 질문 ID만 반환한다.
3. markCompleted: 완료 상태로 변경. 변경 실패 시 예외를 던진다.

세 메서드는 ReportMapper와 같은 DataSource/트랜잭션을 사용해야 한다.
REQUIRES_NEW나 독립 커넥션으로 완료 처리를 커밋하지 않는다.
답변은 제출 후 불변이라는 현재 명세가 전제다. 완료 후 7일 연장 등은 별도 설계가 필요하다.

## 연결 순서
1. 백1의 실제 experience 및 문답 스키마를 초기화한다.
2. 그 뒤 database/experience-report-schema.sql을 등록한다.
3. Gateway 구현체와 ReportService를 Spring bean으로 등록한다.
   생성자 인수: reportMapper, 실제 Gateway bean, transactionManager.
4. 인증 세션의 회원 ID로 ReportGenerationRequest를 구성한다.
5. 소유권/생성 조건을 확인하고 저장 문답으로 AI를 호출한 뒤 saveGeneratedReport(request, generated)를 호출한다.
   저장 단계에서도 소유권과 완료 조건을 다시 확인한다.
6. 저장 성공 후 백1 화면 모델에 reportUrl을 제공한다.

현재 Gateway 구현체와 실제 체험 테이블이 없으므로 ReportService에는 @Service를 붙이지 않았다.
테스트용 Gateway/SQL은 운영 초기화에 등록하지 않는다.

## 조회
- listReports(loginUserId): 본인 목록 최신순.
- getReport(reportId, loginUserId): 없거나 타인 소유이면 null.
- getReportContent(reportId, loginUserId): 위 소유권 조회 후 JSON을 GeneratedReport로 복원.
향후 Controller는 로그인 세션을 사용하고 null 상세를 404로 처리한다.
목록/상세 화면의 동물명 등은 체험·상품 데이터와 추가 연결해야 한다.

## 검증 범위
ReportServiceTest는 별도 HSQL DB에서 저장/완료, 재요청, 완료 변경 후 예외의 롤백,
잘못된 근거, 미완료 거절, 타인 접근, 로그인 누락을 검증한다.
테스트 Gateway는 12개 예시 ID를 제공하며 실제 백1 문항 검증 구현을 대신하지 않는다.
Mapper 테스트는 DB UNIQUE/FK 제약을 별도로 검증한다.
테스트 HSQL DB에서는 동시 저장 요청 두 개가 같은 리포트 한 건을 반환하는 것도 확인했다.
실제 백1 어댑터/운영 DB의 잠금 동작과 실패 상태 복원은 통합 시 추가 검증해야 한다.

## 생성 흐름 추가
ReportGenerationService가 입력 스냅샷 검증, ReportAiClient 호출, 응답 검증 후 이 저장 서비스를 호출한다.
자세한 호출 규격과 오류 처리는 backend2-generation-api.md를 참고한다.
최종 검증: Maven package 성공, 전체 155개 테스트 통과 (실패/오류/건너뜀 0).
