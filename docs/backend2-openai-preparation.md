# 백엔드 2 OpenAI 요청 준비

## 구현 범위
Java 8 소스 호환, 기존 Jackson 사용. 추가 의존성 및 자동 Spring 등록 없음.
OpenAiReportClient HTTP 어댑터를 추가했다. 자동 등록하지 않으므로 기존 Stub 생성·저장 흐름을 유지한다.
OpenAiReportConfig → OpenAiReportRequestBuilder.build(config, context)로
Responses API POST https://api.openai.com/v1/responses 요청 본문만 생성한다.
build는 활성 설정을 요구하지만 네트워크 호출은 하지 않는다.

## 환경변수
| 이름 | 기본값 | 의미 |
| --- | --- | --- |
| REPORT_OPENAI_ENABLED | false | 명시적으로 true/false만 허용 |
| OPENAI_API_KEY | 없음 | 활성 설정에서 필수, Authorization 헤더 전용 |
| REPORT_OPENAI_MODEL | 없음 | 활성 설정에서 필수, 모델을 임의 선택하지 않음 |
| REPORT_OPENAI_REASONING_EFFORT | 생략 | none/minimal/low/medium/high/xhigh, 실제 모델 지원 확인 필요 |
| REPORT_OPENAI_CONNECT_TIMEOUT_MS | 5000 | 연결 제한 |
| REPORT_OPENAI_REQUEST_TIMEOUT_MS | 60000 | HTTP 전체 요청 시간 예산 |
| REPORT_OPENAI_MAX_OUTPUT_TOKENS | 4096 | 최대 출력 토큰 |

설정 로드: OpenAiReportConfig.fromEnvironment(System.getenv()).
테스트는 System.getenv() 대신 가짜 Map을 사용하므로 실제 키를 읽지 않는다.
키는 저장소/설정 예제/요청 본문/로그에 넣지 않는다. 설정 객체 직렬화도 금지한다.
자동 재시도는 0회로 고정. store=false를 요청에 넣는다.
store=false가 모든 종류의 데이터 보존 부재를 의미하지는 않는다.
연결/읽기 타임아웃과 Future의 전체 HTTP 시간 예산을 적용한다. 시간 초과 시 작업 취소와 연결 종료를 시도한다. JVM/DNS/OS에서 인터럽트를 무시하는 작업의 즉시 종료까지 보장하지는 않는다.

## 프롬프트와 스키마
- src/main/resources/ai/report-instructions.txt: 고정 system 지침.
- ReportPromptBuilder.dynamicInput: 서버 스냅샷 검증 후 user 메시지용 JSON 생성.
- 동적 문자열을 고정 프롬프트에 삽입하지 않는다. JSON 이스케이프를 사용한다.
- 문답은 일차/문항 순으로 정렬한 복사본을 사용하며 원본을 변경하지 않는다.
- 회원/체험/상품 ID와 반려동물 이름을 제외한다. 근거용 questionId는 유지한다.
- CareMaterial.checkedAt은 ISO 날짜로 명시 변환한다.
- src/main/resources/ai/report-schema.json: text.format의 strict JSON Schema.
- 두 목록 필수, 추가 속성 금지, 각 항목의 세 필드 모두 필수.
- 준비된 점의 checkQuestion은 string 또는 null, 보완할 점은 비어 있지 않은 string.
- 각 근거 목록 최소 1개, ID는 양의 정수.
- 공백 설명, 두 목록 모두 비어 있음, 근거 중복 및 실제 제출 ID 소속 여부는
  기존 AiReportValidator가 검사한다. Schema만으로 의미적 정확성을 보장하지 않는다.
- 프롬프트의 명령 분리만으로 프롬프트 주입 방어가 완성되는 것은 아니다.

## 실제 연결 전 남은 작업
1. 종별 자료 출처 검증, 자료 부족/사계절 판정 정책을 구현한다.
   현재 요청 준비는 빈 자료도 허용하며 출처의 진위를 검증하지 않는다.
2. 선택한 모델의 Structured Outputs 및 reasoning 지원을 확인한다.
3. [구현 완료] OpenAiReportClient에서 Java HTTP 전송, 연결 제한과 전체 HTTP 요청 취소를 구현했다.
   자동 재시도하지 않으며 상위 서비스의 트랜잭션 금지 규칙을 유지한다.
4. [구현 완료] HTTP 오류·타임아웃·refusal·incomplete·output 누락·비정상 JSON을 검사하고,
   completed 메시지의 output_text만 파싱한다. 오류 응답/키/답변 원문은 로그에 남기지 않는다.
5. [구현 완료] 파싱 시 필수 필드/타입/추가 필드/뒤따르는 토큰을 엄격히 검사하고
   AiReportValidator를 통과한 결과만 기존 저장 서비스로 전달한다.
6. 백1 어댑터 및 Spring 빈을 연결한 뒤 별도 승인된 유료 호출로 생성 품질을 확인한다.

## 검증
OpenAiReportPreparationTest는 환경 설정, 비활성 차단, 요청 본문, 고정/동적 메시지 분리,
이스케이프, 3일/7일 정렬, 자료 날짜, 스키마 필수 필드와 기존 DTO/검증기 호환성을 검사한다.
모든 검증은 오프라인이다. HTTP 전송 코드는 mock HttpURLConnection으로만 실행한다.
Schema의 실제 OpenAI 서버 수락 및 생성 품질은 검증하지 않았다.

## 공식 참고
- https://developers.openai.com/api/docs/quickstart
- https://developers.openai.com/api/docs/guides/structured-outputs
2026-12-06 확인. Responses API text.format / json_schema / strict 구조를 기준으로 준비했다.

검증 결과: 2026-12-06 Maven offline package 성공. 전체 167개 테스트 통과
(기존 155개 + 신규 12개, 실패/오류/건너뜀 0). Java 21에서 main release 8로 컴파일.
기존 JSP에 대한 OpenRewrite 파싱 경고는 있었으나 빌드는 성공했다.
원격 feature/backend2-ai-report의 HEAD가 fbc3dc0df7d49dc6f76bad83a6103fe5895478b1임을
git ls-remote로 확인했다. 이번 작업에서는 커밋·푸시·유료 API 호출을 하지 않았다.


## HTTP 어댑터 연결 (명시적 활성화 필요)
ReportAiClient ai = new OpenAiReportClient(OpenAiReportConfig.fromEnvironment(System.getenv()));
이 객체를 기존 ReportGenerationService 생성자에 전달한다.
현재 자동 빈 등록/기본 Stub 교체는 하지 않았다. 생성자는 통신하지 않으며
generateReport 호출에서만 활성 설정과 트랜잭션/입력을 검사한 뒤 전송한다.
실제 운영 연결 전에는 위 1, 2, 6번 조건이 여전히 필요하다.

POST 대상은 OpenAI HTTPS URL로 고정한다. 리다이렉트와 자동 재전송은 허용하지 않는다.
HTTP 비정상 상태/연결 실패/호출자 인터럽트는 AI_UNAVAILABLE,
연결·읽기·전체 HTTP 시간 초과는 AI_TIMEOUT,
응답 거부·중단·형식 오류·근거 오류·1 MiB 초과 응답은 AI_INVALID_RESPONSE이다.
호출자 인터럽트 플래그는 보존한다. 원문/키를 노출할 수 있는 예외 cause와 오류 본문은 전달하지 않는다.
completed 응답에서 reasoning 항목은 건너뛰고 assistant의 completed message 내
단 하나의 output_text만 허용한다. JSON 중복 키/누락/추가 필드/타입 강제 변환도 거부한다.
원격 오류나 검증 실패를 정상 리포트로 대체하지 않는다.

HTTP 구현 최종 검증: 전체 177개 테스트 통과(신규 HTTP mock 10개 포함),
실패/오류/건너뜀 0, Maven offline package 및 WAR 생성 성공.
기존 수정 보존을 위해 이번 빌드에서는 rewrite/formatter/impsort/license 자동 편집을 비활성화했다.
실제 API 키 조회, 외부 HTTP 호출, 커밋, 푸시는 하지 않았다.

## 최종 연결 설정 (이 절이 이전 Stub 고정 설명을 대체)
기본값은 질문/리포트 모두 Stub이다. AiClientFactory가 각각의 명시적 true 플래그만 확인한다.
키가 있다는 이유만으로 활성화하지 않는다. 승인받기 전에는 두 플래그를 false로 유지한다.
승인 후 서버 프로세스 환경변수:
- OPENAI_API_KEY: 별도 안전한 환경 설정에 입력. 코드/채팅/저장소에 기록하지 않음.
- REPORT_OPENAI_MODEL=gpt-5.4-mini-2026-03-17
- REPORT_OPENAI_REASONING_EFFORT=low
- REPORT_OPENAI_MAX_OUTPUT_TOKENS=4096
- REPORT_OPENAI_ENABLED=true (리포트만 실제 호출)
- QUESTION_OPENAI_ENABLED=true (질문도 실제 호출, 기본 false)
두 클라이언트가 모델·토큰·시간 설정을 공유한다. 변경 후 서버 재시작이 필요하다.
첫 유료 검증은 리포트만 켜고 작은 입력 1건으로 진행한다. 질문까지 켜면 체험당 호출 횟수가 증가한다.
모델은 참고 해커톤과 일치하는 GPT-5.4 mini 고정 스냅샷을 선정했다.
Responses 및 Structured Outputs, low reasoning 지원을 공식 문서에서 확인했다.
계정별 접근 가능 여부/생성 품질은 유료 호출 없이 확정할 수 없다.
공식 모델 문서: https://developers.openai.com/api/docs/models/gpt-5.4-mini
확인일: 2026-12-06.

OpenAiResponsesTransport가 양쪽 HTTP/시간 제한/거부·중단/엄격 JSON 파싱을 공유한다.
OpenAiQuestionClient는 question-instructions.txt와 question-schema.json을 사용한다.
첫 문항 choice 3개, 나머지 text와 빈 options를 검사하며 잘못된 응답을 저장하지 않는다.

## 돌봄 근거 범위
ai/care-materials.json에 원문 확인 후 작성한 짧은 한국어 요약과 기관·문서·URL·확인일을 보관한다.
실행 중에는 외부 페이지를 수집하지 않는다. 자료의 출처와 확인일은 각 항목에서 확인할 수 있다.

- JPetStore 상품 16종의 기본 특성과 분류별 공통 자료를 함께 사용한다. 개·고양이·새는 분류별 계절 자료를 공유한다. 어류와 파충류는 상품별로 계절 자료를 구분한다.
- `CareMaterialCatalog.forDay`는 1~3일차에 기본 자료를, 4~7일차에는 기본 자료와 각각 봄·여름·가을·겨울 자료를 전달한다. 3일 리포트에는 기본 자료만 전달한다. 7일 리포트는 해당 동물의 사계절 자료를 함께 사용한다.
- 실내 조명과 외풍처럼 계절에 따라 달라지는 생활 환경도 장면에 활용한다. 일부 개체의 관찰 기록을 종 전체에 적용하지 않는다. 타이거샤크와 방울뱀은 관찰 전용이다.
- 질문은 동물의 1인칭, 선택지는 사용자가 동물에게 하는 말이다. 화면에서 이름표를 보여 주므로 질문 생성 요청에서 `petName` 필드를 제외한다. 사용자가 직접 입력한 답변은 그대로 유지한다.
- `sceneCue`는 체험·항목·일차에 따라 정해지는 가상의 일상 배경이다. 자료에 없는 사육 수치, 치료 방법, 입양 적합성을 추론하지 않는다.

## 인수인계
- feat/kwm ae526a6에서 가져온 백1 코드와 연동 수정이 작업 트리에 있다. HEAD는 fbc3dc0이며 새 커밋/푸시 없음. 최종 확인 시 MERGE_HEAD는 없으므로 병합 진행 상태로 간주하지 않는다.
- 백1 답변·진행 상태 트랜잭션 반환 뒤 질문/리포트 생성. 생성 중 DB 잠금 유지하지 않음.
- 실패 시 저장 문답 보존. retry POST는 서버 상태·세션 소유권에 따라 처리.
- 실제 데이터는 내장 HSQL로 서버 재시작 시 초기화된다. 운영 영구 DB 배포는 별도 작업.
- API 요청 자동 재시도 없음. 동시 요청은 저장 중복을 막지만 AI 중복 호출 비용 억제는 별도 개선 사항.
- 애플리케이션 실패 로그에 API 키/사용자 입력/응답 원문을 추가하지 말 것.
- 변경된 HTTP 공통 처리, 자료 매칭, 질문 스키마, 3일 종료와 실패 재시도만 골라 15개 테스트 통과.
- 전체 테스트를 다시 돌리지 않았으며 기존 188개 통과 기록은 이전 버전 기준이다.
- Maven package 성공, target/jpetstore.war 생성.

## 최종 브라우저 검증
앞선 브라우저 미검증 기록을 대체한다.
로컬 Tomcat 9와 headless Chrome에서 기본 Stub 모드로 로그인 → 설정 → 3일간 12개 답변 → 체험 종료 → 소유자 리포트 화면을 실제 클릭/입력하여 확인했다. JavaScript 오류 0건.
Question.jsp의 3일 종료/7일 연장 버튼을 표시하고 중첩 form을 제거했다.
7일 전체 브라우저 흐름과 실제 모델 응답 품질은 이번 검증 범위가 아니다.
필수 자동 테스트 15개 및 WAR 빌드 성공. 화면 수정 후 브라우저 흐름을 재확인했다.
검증용 서버와 브라우저는 종료했다. 유료 API 호출, 커밋, 푸시는 하지 않았다.
남은 외부 검증은 명시적 승인 후 리포트 1건으로 모델 접근 권한과 응답 품질을 확인하는 것이다.

## 2026-12-07 중복 호출 억제 및 1차 자료 보강 기록
GenerationGate를 두 Experience*Workflow의 진입점에 적용했다. 현재 단일 Tomcat/JVM에서 같은 체험의 질문 또는 리포트 생성이 이미 실행 중이면 추가 생성 없이 반환한다. 질문은 true(질문 단계 처리 중), 리포트는 null(생성 중)을 반환하며 기존 상태 조회를 이용한다. 소유권은 중복 요청에도 검사하고, 권한 확보 후 DB 상태를 다시 읽는다. 성공/실패 모두 finally에서 권한을 해제한다. 이미 완료된 질문/리포트는 재생성하지 않는다.
이 구현은 앞서 제안한 DB lease가 아닌 JVM 범위의 동시 실행 억제이다. AI 호출 중 DB 잠금을 유지하지 않고, 진행 중인 호출의 권한을 시간 만료로 빼앗지 않는다. HTTP 전체 타임아웃 이후에는 재시도 가능하다. 서버 여러 대/중복 배포 간 중복 호출이나 원격 요청이 처리된 직후 연결이 끊긴 경우의 재과금까지 보장하지 않는다. 그런 운영 환경은 공유 DB lease와 저장 fencing이 별도로 필요하다. 생성은 반드시 이 워크플로를 통해 호출한다.

자료는 4개에서 8개로 보강했다. 새 자료의 원문 URL과 확인일은 ai/care-materials.json에 저장했다.
- 개 6상품: 입양 준비 + RSPCA 놀이/생활환경 일반 자료. 품종별 운동 처방 아님.
- 고양이 2상품: 입양 준비 + RSPCA 휴식/화장실/숨을 곳 일반 자료.
- 금붕어: 기존 RSPCA 수조 준비 자료 유지.
- 코이 FI-FW-01: OATA 연못·여과·수질 확인 준비 자료 추가.
- 그린이구아나 RP-LI-02: 상품 설명의 green에 근거해 RSPCA 그린이구아나 환경 준비 자료 추가. 다른 이구아나 종에는 적용하지 않는다.
- 반려조 2상품: 기존 RSPCA 일반 준비 자료 유지. 종별 상세 사육 지침 아님.
- 해수 Angelfish FI-SW-01은 정확한 종이 불명확, Tiger Shark FI-SW-02와 Rattlesnake RP-SN-01은 적합한 돌봄 근거 미확보로 실제 생성 차단 유지.
당시 등록된 16상품 중 13상품에 준비용 근거가 있었고 3상품은 차단 상태였다. 이때까지 자료는 모두 GENERAL이었다. 수치·치료·계절별 전문 지침은 추가하지 않았다.
프론트/JSP/컨트롤러/DB 스키마는 이번 작업에서 변경하지 않았다. 백1은 중복 요청으로 null이 반환되어도 생성 실패로 처리하지 말고 현재 체험 상태를 조회해야 한다.

이번 변경 검증: 필수 8개 테스트 통과(실패/오류/건너뜀 0), Maven offline test BUILD SUCCESS. 동시 질문/리포트 호출 각 1회, 소유권, 실패 후 재시도, 자료 매칭 및 질문 HTTP mock 검증. 실제 유료 호출·커밋·푸시 없음.

## 2026-12-07 종별·계절별 자료와 대화 변경

기존 11건에 상품별 기본 자료 16건과 계절 자료 36건을 더했다. 현재 16상품 모두 기본 자료와 네 계절의 자료를 사용할 수 있다. 근거 범위와 요청 구성은 위 ‘돌봄 근거 범위’에 정리했다.

자동 테스트에서는 상품마다 7일간 첫 문항의 세 선택지와 후속 질문을 확인한다. OpenAI 요청 형식과 응답 처리는 모의 응답으로 검사한다. 실제 모델의 표현과 다양성은 별도 확인이 필요하다.
