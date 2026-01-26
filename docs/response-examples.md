# Response Examples

이 문서는 API 응답 형식을 통일하는 목적에서 예시를 제공합니다.
기본 성공 응답은 BaseResDto를 사용하며, 실제 데이터는 data에 담습니다.

## BaseResDto 형식

```json
{
  "code": 0,
  "msg": "성공",
  "data": {}
}
```
## 예외 로그 처리 가이드

예외 스택트레이스는 GlobalExceptionHandler에서만 기록합니다.
컨트롤러/서비스에서 중복 로그를 남기지 않도록 하고,
비즈니스 예외는 warn 또는 info, 예상치 못한 예외는 error로 기록합니다.

예시:

```java
@ExceptionHandler(CustomApiException.class)
public ResponseEntity<Object> handleCustomApiException(CustomApiException e) {
    log.warn("Business error: {}", e.getErrorCode().name());
    BaseErrorCode code = e.getErrorCode();
    return new ResponseEntity<>(BaseResDto.error(code), code.getHttpStatus());
}

@ExceptionHandler(Exception.class)
public ResponseEntity<Object> handleException(Exception e) {
    log.error("Unhandled error", e);
    return new ResponseEntity<>(BaseResDto.error(BaseErrorCode.ETC_ERROR),
            BaseErrorCode.ETC_ERROR.getHttpStatus());
}
```

## 로그인 성공 예시

### 요청

```http
POST /api/be/v1/users/login
Content-Type: application/json

{
  "id": "user1",
  "password": "password"
}
```

### 응답

```json
{
  "code": 0,
  "msg": "성공",
  "data": {
    "id": "user1",
    "name": "홍길동",
    "email": "user1@example.com",
    "company": "LG",
    "department": "Engineering",
    "permissionCode": "1",
    "permissionName": "ADMIN",
    "token": "<jwt>",
    "expirationTime": 3600000,
    "hasExistingSession": false
  }
}
```

## 데이터 없는 성공 예시

```json
{
  "code": 0,
  "msg": "성공",
  "data": null
}
```

## 파일 다운로드 예시

파일 다운로드는 바이너리 응답이므로 BaseResDto로 감싸지 않습니다.

```http
GET /api/be/v1/users/login5
```

응답은 파일 스트림이며 Content-Disposition 헤더에 attachment가 포함됩니다.
### 파일 다운로드 컨트롤러 예시

```java
@GetMapping("/login5")
public ResponseEntity<Resource> downloadTestImage() {
    Resource resource = new ClassPathResource("test/testImage.png");
    return ResponseEntity.ok()
            .contentType(MediaType.IMAGE_PNG)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"testImage.png\"")
            .body(resource);
}
```
### 일반 REST API 컨트롤러 예시

```java
@PostMapping("/login")
public ResponseEntity<?> login(@RequestBody LoginRequest request) {
    log.info("[UserController] Login request received for ID: {}", request.getId());
    UserDto user = userService.login(request, false);
    log.info("[UserController] Login successful for ID: {}", user.getId());
    return ResponseEntity.ok(user);
}

@PostMapping("/login2")
public UserDto login2(@RequestBody LoginRequest request) {
    log.info("[UserController] Login request received for ID: {}", request.getId());
    UserDto user = userService.login(request, false);
    log.info("[UserController] Login successful for ID: {}", user.getId());
    return user;
}

@PostMapping("/login3")
public void login3(@RequestBody LoginRequest request) {
    log.info("[UserController] Login request received for ID: {}", request.getId());
    UserDto user = userService.login(request, false);
    log.info("[UserController] Login successful for ID: {}", user.getId());
}

```
