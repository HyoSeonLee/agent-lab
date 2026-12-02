# 회원 상태(정지·해제) 스펙

## 1. 목표와 범위

### 목표
관리자가 회원을 정지하거나 정지를 해제할 수 있게 한다. 상태별 목록 조회로 정지된 회원을 확인할 수 있고, 정지된 회원은 이름을 바꿀 수 없다.

### 포함
- 회원 상태 개념 도입: `ACTIVE`(정상), `SUSPENDED`(정지) 두 가지
- 회원 정지 API
- 회원 정지 해제 API
- 회원 목록 조회에 상태 필터(`status` 쿼리 파라미터) 추가
- 정지된 회원의 이름 변경 차단
- 회원 응답 JSON에 `status` 필드 추가(기존 필드는 그대로 유지)

### 제외
- 정지 사유, 정지 기간, 자동 해제
- 정지·해제 이력 저장
- 인증·권한(누가 정지할 수 있는지) 검사
- 이름 변경 외 다른 API(조회, 검색, 개수, 삭제)의 동작 변경
- `ACTIVE`, `SUSPENDED` 외의 상태(탈퇴, 휴면 등)
- 영구 저장소 도입(기존 메모리 저장 방식 유지)

## 2. API 계약

공통: 기본 경로는 `/api/members`. 에러 응답 형식은 `{"code": "...", "message": "..."}`.

회원 응답 형식(기존 필드 + `status` 추가):
```json
{ "id": 1, "name": "홍길동", "email": "hong@example.com", "status": "ACTIVE" }
```

### 2.1 회원 정지
- 메서드·경로: `PATCH /api/members/{id}/suspend`
- 요청 본문: 없음
- 응답
  - `200 OK`: 정지된 회원 (`status`가 `SUSPENDED`)
  - `404 Not Found`: `{"code": "MEMBER_NOT_FOUND", "message": "회원을 찾을 수 없습니다. id={id}"}`

### 2.2 회원 정지 해제
- 메서드·경로: `PATCH /api/members/{id}/activate`
- 요청 본문: 없음
- 응답
  - `200 OK`: 해제된 회원 (`status`가 `ACTIVE`)
  - `404 Not Found`: `{"code": "MEMBER_NOT_FOUND", "message": "회원을 찾을 수 없습니다. id={id}"}`

### 2.3 회원 목록 조회(상태 필터 추가)
- 메서드·경로: `GET /api/members?status={ACTIVE|SUSPENDED}`
- `status` 파라미터는 선택
  - 없으면: 기존과 동일하게 전체 회원을 id 오름차순으로 반환
  - 있으면: 해당 상태의 회원만 id 오름차순으로 반환
- 응답
  - `200 OK`: 회원 배열(해당 회원이 없으면 빈 배열 `[]`)
  - `400 Bad Request`: 허용되지 않은 `status` 값일 때 `{"code": "INVALID_MEMBER_STATUS", "message": "..."}`

### 2.4 회원 이름 변경(기존 API, 규칙 추가)
- 메서드·경로: `PATCH /api/members/{id}/name` (기존과 동일)
- 요청 본문: `{"name": "..."}` (기존과 동일)
- 응답
  - `200 OK`: 이름이 바뀐 회원 (기존과 동일, 대상이 `ACTIVE`일 때)
  - `404 Not Found`: `MEMBER_NOT_FOUND` (기존과 동일)
  - `409 Conflict`: 대상 회원이 `SUSPENDED`일 때 `{"code": "MEMBER_SUSPENDED", "message": "정지된 회원은 이름을 변경할 수 없습니다. id={id}"}`

## 3. 규칙

1. 새로 등록되는 회원의 상태는 항상 `ACTIVE`다. 등록 요청 본문은 바뀌지 않으며, 등록 요청으로 상태를 지정할 수 없다.
2. 정지는 회원 상태를 `SUSPENDED`로, 해제는 `ACTIVE`로 바꾼다. 상태 외의 필드(id, name, email)는 바뀌지 않는다.
3. 정지된 회원에 대한 이름 변경 요청은 거부되며, 이름은 바뀌지 않는다.
4. 존재 여부 검사가 상태 검사보다 먼저다. 없는 회원이면 상태와 관계없이 404를 반환한다.
5. 회원 상태가 없는 기존 방식(id, name, email만으로)으로 만든 회원 객체는 `ACTIVE`로 취급한다. 기존 테스트가 이 방식으로 회원을 만들고 있으므로 이 생성 방식은 그대로 유지되어야 한다.
6. 404 처리는 기존 회원 전용 예외 흐름을 따르고, 새 에러(`MEMBER_SUSPENDED`, `INVALID_MEMBER_STATUS`)도 기능별 전용 예외를 던져 전역 예외 처리기에서 응답으로 바꾼다.
7. 다음 기존 API의 동작은 바꾸지 않는다: 단건 조회, `status` 없는 목록 조회, 이메일 검색, 개수 조회, 등록, 삭제. 응답에 `status` 필드가 추가되는 것 외에는 상태 코드와 기존 필드 값이 동일해야 한다.
8. 개수 조회는 상태와 관계없이 전체 회원 수를 반환한다(기존 동작 유지).
9. 정지된 회원도 단건 조회·이메일 검색·삭제가 가능하다(기존 동작 유지).
10. 기존 테스트는 수정 없이 모두 통과해야 한다.
11. 빌드 의존성은 추가하지 않는다.
12. 정지·해제는 멱등하다. 이미 `SUSPENDED`인 회원을 정지하거나 이미 `ACTIVE`인 회원을 해제해도 200과 현재 회원을 반환한다.
13. `status` 쿼리 값은 대문자 `ACTIVE`, `SUSPENDED`만 허용한다. 값이 비어 있으면(`status=`) 파라미터가 없는 것으로 보고 전체 회원을 반환한다.

## 4. 완료 조건

1. `ACTIVE` 회원에게 `PATCH /api/members/{id}/suspend`를 호출하면 200과 함께 `status`가 `SUSPENDED`인 회원이 반환된다.
2. 없는 id로 `PATCH /api/members/{id}/suspend`를 호출하면 404와 `code`가 `MEMBER_NOT_FOUND`인 응답이 반환된다.
3. `SUSPENDED` 회원에게 `PATCH /api/members/{id}/activate`를 호출하면 200과 함께 `status`가 `ACTIVE`인 회원이 반환된다.
4. 없는 id로 `PATCH /api/members/{id}/activate`를 호출하면 404와 `code`가 `MEMBER_NOT_FOUND`인 응답이 반환된다.
5. 회원을 정지해도 응답의 `id`, `name`, `email` 값은 정지 전과 같다.
6. `GET /api/members?status=SUSPENDED`는 정지된 회원만 id 오름차순으로 반환한다.
7. `GET /api/members?status=ACTIVE`는 정상 회원만 id 오름차순으로 반환한다.
8. 해당 상태의 회원이 없으면 `GET /api/members?status=SUSPENDED`는 200과 빈 배열을 반환한다.
9. `GET /api/members?status=UNKNOWN`은 400과 `code`가 `INVALID_MEMBER_STATUS`인 응답을 반환한다.
10. `status` 파라미터 없이 `GET /api/members`를 호출하면 상태와 관계없이 전체 회원이 반환된다.
11. `SUSPENDED` 회원에게 `PATCH /api/members/{id}/name`을 호출하면 409와 `code`가 `MEMBER_SUSPENDED`인 응답이 반환된다.
12. 11번 요청 후 해당 회원을 조회하면 이름이 요청 전과 같다.
13. 정지 후 해제된 회원에게 `PATCH /api/members/{id}/name`을 호출하면 200과 바뀐 이름이 반환된다.
14. 없는 id로 `PATCH /api/members/{id}/name`을 호출하면 여전히 404와 `MEMBER_NOT_FOUND`가 반환된다.
15. `POST /api/members`로 등록한 회원의 응답 `status`는 `ACTIVE`다.
16. id, name, email만으로 만든 회원 객체의 상태는 `ACTIVE`다.
17. 회원 응답 JSON에 `status` 필드가 포함된다.
18. `./gradlew test` 실행 시 기존 테스트를 포함한 모든 테스트가 통과한다.
19. 이미 `SUSPENDED`인 회원에게 `PATCH /api/members/{id}/suspend`를 다시 호출하면 200과 `status`가 `SUSPENDED`인 회원이 반환된다.
20. `GET /api/members?status=suspended`(소문자)는 400과 `code`가 `INVALID_MEMBER_STATUS`인 응답을 반환한다.
21. `GET /api/members?status=`(빈 값)은 200과 전체 회원을 반환한다.
22. 정지된 회원도 `GET /api/members/{id}` 단건 조회는 200, `DELETE /api/members/{id}` 삭제는 기존과 같은 성공 응답을 반환한다.

## 5. 미결 사항

없음 (검토에서 결정: 정지·해제 멱등 200, 이름 변경 거부 409, 응답 status 필드 추가 허용, status 값 대문자만, 빈 값은 전체 조회, 경로 유지, 정지 회원 삭제 허용, 개수 조회 필터 제외)
