# shop-app 상품 CRUD 구현 과제 명세서

## 0. 작업 목표

Spring Boot 기반의 간단한 쇼핑몰 상품 관리 API를 구현한다.

6주차 세션에서 배운 Spring MVC 구조를 바탕으로, 게시글 CRUD가 아니라 **상품(Product) CRUD API**를 구현하는 것이 목표이다.

이번 과제를 통해 다음 내용을 복습한다.

- Spring MVC 구조
- Controller / Service / Repository 역할 분리
- Entity / DTO 분리
- Spring Data JPA를 활용한 기본 CRUD
- 예외 처리
- Swagger API 문서 확인

---

## 1. 프로젝트 기본 세팅

### 1.1 Spring Boot 프로젝트 생성 요구사항

- Java 17
- Gradle
- 프로젝트 이름: `shop-app`

### 1.2 Dependencies

다음 의존성을 추가한다.

- Spring Web
- Spring Data JPA
- MySQL Driver
- Lombok
- Springdoc OpenAPI

`build.gradle`에 Springdoc OpenAPI 의존성이 없다면 아래 의존성을 추가한다.

```gradle
implementation 'org.springdoc:springdoc-openapi-starter-webmvc-ui:2.8.8'
```

---

## 2. MySQL 연결 설정

### 2.1 DB 생성

MySQL에서 아래 DB를 생성한다.

> 원문 명세서에는 `utf8mb4COLLATE`처럼 공백이 빠져 있으므로 아래처럼 수정해서 사용한다.

```sql
CREATE DATABASE shop_app
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

---

### 2.2 `application.properties` 설정

DB 비밀번호는 환경변수 방식으로 작성한다.

`src/main/resources/application.properties`

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/shop_app?serverTimezone=Asia/Seoul&characterEncoding=UTF-8
spring.datasource.username=root
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

실행 전 터미널에서 환경변수를 설정한다.

macOS / Linux:

```bash
export DB_PASSWORD=본인_MySQL_비밀번호
```

Windows PowerShell:

```powershell
$env:DB_PASSWORD="본인_MySQL_비밀번호"
```

---

## 3. 패키지 구조

> Java 패키지명에는 하이픈(`-`)을 사용할 수 없다.  
> 따라서 `com.example.shop-app`이 아니라 `com.example.shopapp`으로 만든다.

기본 패키지:

```text
com.example.shopapp
```

생성할 패키지 구조:

```text
com.example.shopapp
 ├─ controller
 ├─ service
 ├─ repository
 ├─ domain
 ├─ dto
 └─ exception
```

---

## 4. API 목록

| Method | URL | 설명 |
| --- | --- | --- |
| `POST` | `/api/products` | 상품 등록 |
| `GET` | `/api/products` | 상품 전체 조회 |
| `GET` | `/api/products/{productId}` | 상품 단건 조회 |
| `PATCH` | `/api/products/{productId}` | 상품 수정 |
| `DELETE` | `/api/products/{productId}` | 상품 삭제 |
| `GET` | `/api/products/search?keyword={keyword}` | 상품명 검색 |

---

## 5. Entity 설계

### 5.1 Member

필드:

| 필드 | 타입 |
| --- | --- |
| `id` | `Long` |
| `nickname` | `String` |
| `createdAt` | `LocalDateTime` |
| `updatedAt` | `LocalDateTime` |

구현 방향:

- `@Entity`
- `@Table(name = "members")`
- `@Id`
- `@GeneratedValue(strategy = GenerationType.IDENTITY)`
- `@Column`
- Lombok 사용 가능
  - `@Getter`
  - `@NoArgsConstructor(access = AccessLevel.PROTECTED)`

---

### 5.2 Product

필드:

| 필드 | 타입 |
| --- | --- |
| `id` | `Long` |
| `member` | `Member` |
| `name` | `String` |
| `description` | `String` |
| `price` | `Integer` |
| `createdAt` | `LocalDateTime` |
| `updatedAt` | `LocalDateTime` |

구현 방향:

- `@Entity`
- `@Table(name = "products")`
- `@ManyToOne(fetch = FetchType.LAZY)`
- `@JoinColumn(name = "member_id", nullable = false)`
- 상품 수정용 메서드 작성
  - `update(String name, String description, Integer price)`
- 생성 시각과 수정 시각은 `@PrePersist`, `@PreUpdate`로 처리해도 된다.

---

## 6. 테스트용 Member 데이터

회원가입 기능은 아직 구현하지 않으므로 MySQL에서 직접 Member 데이터를 넣는다.

> 원문 명세서에는 `INSERT IGNOREINTO`처럼 공백이 빠져 있으므로 아래처럼 수정해서 사용한다.

```sql
INSERT IGNORE INTO shop_app.members (id, nickname, created_at, updated_at)
VALUES
    (1, '멋쟁이', NOW(), NOW()),
    (2, '사자', NOW(), NOW());
```

주의:

- 먼저 Spring Boot 애플리케이션을 한 번 실행해서 `members` 테이블이 생성되었는지 확인한다.
- 테이블명이 `member`로 생성되었다면 Entity의 `@Table(name = "members")` 설정을 확인한다.

---

## 7. DTO 설계

### 7.1 ProductCreateRequest

| 필드 | 타입 |
| --- | --- |
| `sellerId` | `Long` |
| `name` | `String` |
| `description` | `String` |
| `price` | `Integer` |

역할:

- 상품 등록 요청을 받을 때 사용한다.
- `sellerId`를 이용해 Member를 조회한 뒤 Product의 판매자로 연결한다.

---

### 7.2 ProductUpdateRequest

| 필드 | 타입 |
| --- | --- |
| `name` | `String` |
| `description` | `String` |
| `price` | `Integer` |

역할:

- 상품 수정 요청을 받을 때 사용한다.

---

### 7.3 ProductResponse

| 필드 | 타입 |
| --- | --- |
| `id` | `Long` |
| `sellerId` | `Long` |
| `sellerNickname` | `String` |
| `name` | `String` |
| `description` | `String` |
| `price` | `Integer` |
| `createdAt` | `LocalDateTime` |
| `updatedAt` | `LocalDateTime` |

역할:

- 상품 등록, 조회, 수정 결과를 클라이언트에게 반환할 때 사용한다.
- Entity를 직접 반환하지 말고 Response DTO로 변환해서 반환한다.

---

## 8. Repository 설계

### 8.1 MemberRepository

```java
public interface MemberRepository extends JpaRepository<Member, Long> {
}
```

---

### 8.2 ProductRepository

```java
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByNameContaining(String keyword);

    // 최신순 정렬까지 적용하려면 아래 메서드를 사용한다.
    List<Product> findByNameContainingOrderByCreatedAtDesc(String keyword);
}
```

과제 요구사항에서 상품명 검색 API가 있으므로 `findByNameContaining` 또는 `findByNameContainingOrderByCreatedAtDesc`를 반드시 구현한다.

---

## 9. Service 구현 요구사항

`ProductService`에서 비즈니스 로직을 처리한다.

구현할 메서드 예시:

```java
public ProductResponse createProduct(ProductCreateRequest request)

public List<ProductResponse> getAllProducts()

public ProductResponse getProduct(Long productId)

public ProductResponse updateProduct(Long productId, ProductUpdateRequest request)

public void deleteProduct(Long productId)

public List<ProductResponse> searchProducts(String keyword)
```

### 9.1 상품 등록

처리 흐름:

1. 요청값 검증
   - 상품명 비어 있으면 `INVALID_PRODUCT_NAME`
   - 상품 설명 비어 있으면 `INVALID_PRODUCT_DESCRIPTION`
   - 가격이 null이거나 0 이하이면 `INVALID_PRODUCT_PRICE`
2. `sellerId`로 Member 조회
3. Member가 없으면 `MEMBER_NOT_FOUND`
4. Product 생성
5. Product 저장
6. ProductResponse 반환

---

### 9.2 상품 전체 조회

처리 흐름:

1. Product 전체 조회
2. ProductResponse 리스트로 변환
3. 반환

선택 사항:

- 최신순 정렬을 원하면 Repository에 `findAllByOrderByCreatedAtDesc()`를 추가할 수 있다.

---

### 9.3 상품 단건 조회

처리 흐름:

1. `productId`로 Product 조회
2. 없으면 `PRODUCT_NOT_FOUND`
3. ProductResponse로 변환
4. 반환

---

### 9.4 상품 수정

처리 흐름:

1. `productId`로 Product 조회
2. 없으면 `PRODUCT_NOT_FOUND`
3. 요청값 검증
4. Product의 `update()` 메서드 호출
5. 수정된 ProductResponse 반환

`@Transactional`을 사용하면 JPA 변경 감지로 update query가 실행된다.

---

### 9.5 상품 삭제

처리 흐름:

1. `productId`로 Product 조회
2. 없으면 `PRODUCT_NOT_FOUND`
3. Product 삭제
4. 응답은 `204 No Content` 권장

---

### 9.6 상품명 검색

처리 흐름:

1. `keyword`를 query parameter로 받음
2. `productRepository.findByNameContainingOrderByCreatedAtDesc(keyword)` 호출
3. ProductResponse 리스트로 변환
4. 반환

---

## 10. Controller 구현 요구사항

`ProductController`에서 HTTP 요청과 응답을 처리한다.

기본 경로:

```java
@RequestMapping("/api/products")
```

구현할 API:

```java
@PostMapping
public ResponseEntity<ProductResponse> createProduct(@RequestBody ProductCreateRequest request)

@GetMapping
public ResponseEntity<List<ProductResponse>> getAllProducts()

@GetMapping("/{productId}")
public ResponseEntity<ProductResponse> getProduct(@PathVariable Long productId)

@PatchMapping("/{productId}")
public ResponseEntity<ProductResponse> updateProduct(
        @PathVariable Long productId,
        @RequestBody ProductUpdateRequest request
)

@DeleteMapping("/{productId}")
public ResponseEntity<Void> deleteProduct(@PathVariable Long productId)

@GetMapping("/search")
public ResponseEntity<List<ProductResponse>> searchProducts(@RequestParam String keyword)
```

응답 상태 코드 권장:

| 기능 | Status |
| --- | --- |
| 상품 등록 | `201 Created` |
| 전체 조회 | `200 OK` |
| 단건 조회 | `200 OK` |
| 상품 수정 | `200 OK` |
| 상품 삭제 | `204 No Content` |
| 상품 검색 | `200 OK` |

---

## 11. 예외 처리

아래 상황에 대해 예외 처리를 구현한다.

| 상황 | Error Code | Status |
| --- | --- | --- |
| 상품을 찾을 수 없음 | `PRODUCT_NOT_FOUND` | 404 |
| 등록자를 찾을 수 없음 | `MEMBER_NOT_FOUND` | 404 |
| 상품명이 비어 있음 | `INVALID_PRODUCT_NAME` | 400 |
| 상품 설명이 비어 있음 | `INVALID_PRODUCT_DESCRIPTION` | 400 |
| 상품 가격이 0 이하 | `INVALID_PRODUCT_PRICE` | 400 |
| 서버 오류 | `INTERNAL_SERVER_ERROR` | 500 |

에러 응답 형식:

```json
{
  "code": "PRODUCT_NOT_FOUND",
  "message": "상품을 찾을 수 없습니다."
}
```

---

## 12. 예외 처리 클래스 설계

### 12.1 ErrorCode

`exception/ErrorCode.java`

```java
public enum ErrorCode {

    PRODUCT_NOT_FOUND("PRODUCT_NOT_FOUND", "상품을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    MEMBER_NOT_FOUND("MEMBER_NOT_FOUND", "등록자를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    INVALID_PRODUCT_NAME("INVALID_PRODUCT_NAME", "상품명은 비어 있을 수 없습니다.", HttpStatus.BAD_REQUEST),
    INVALID_PRODUCT_DESCRIPTION("INVALID_PRODUCT_DESCRIPTION", "상품 설명은 비어 있을 수 없습니다.", HttpStatus.BAD_REQUEST),
    INVALID_PRODUCT_PRICE("INVALID_PRODUCT_PRICE", "상품 가격은 0보다 커야 합니다.", HttpStatus.BAD_REQUEST),
    INTERNAL_SERVER_ERROR("INTERNAL_SERVER_ERROR", "서버 오류가 발생했습니다.", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final String message;
    private final HttpStatus status;
}
```

Lombok `@Getter`, `@RequiredArgsConstructor`를 사용해도 된다.

---

### 12.2 BusinessException

`exception/BusinessException.java`

```java
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
```

---

### 12.3 ErrorResponse

`exception/ErrorResponse.java`

```java
@Getter
@AllArgsConstructor
public class ErrorResponse {

    private String code;
    private String message;

    public static ErrorResponse from(ErrorCode errorCode) {
        return new ErrorResponse(errorCode.getCode(), errorCode.getMessage());
    }
}
```

---

### 12.4 GlobalExceptionHandler

`exception/GlobalExceptionHandler.java`

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException e) {
        ErrorCode errorCode = e.getErrorCode();
        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ErrorResponse.from(errorCode));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception e) {
        return ResponseEntity
                .status(ErrorCode.INTERNAL_SERVER_ERROR.getStatus())
                .body(ErrorResponse.from(ErrorCode.INTERNAL_SERVER_ERROR));
    }
}
```

---

## 13. 검증 로직

Service 내부에서 직접 검증 메서드를 만들어 사용한다.

예시:

```java
private void validateCreateRequest(ProductCreateRequest request) {
    if (request.getName() == null || request.getName().isBlank()) {
        throw new BusinessException(ErrorCode.INVALID_PRODUCT_NAME);
    }

    if (request.getDescription() == null || request.getDescription().isBlank()) {
        throw new BusinessException(ErrorCode.INVALID_PRODUCT_DESCRIPTION);
    }

    if (request.getPrice() == null || request.getPrice() <= 0) {
        throw new BusinessException(ErrorCode.INVALID_PRODUCT_PRICE);
    }
}
```

수정 요청도 같은 기준으로 검증한다.

---

## 14. Swagger 확인

애플리케이션 실행 후 아래 주소에서 Swagger UI를 확인한다.

```text
http://localhost:8080/swagger-ui.html
```

또는 환경에 따라 아래 주소로 접속한다.

```text
http://localhost:8080/swagger-ui/index.html
```

Swagger에서 다음 API를 직접 테스트한다.

- 상품 등록
- 상품 전체 조회
- 상품 단건 조회
- 상품 수정
- 상품 삭제
- 상품명 검색
- 예외 응답 확인

---

## 15. 수동 API 테스트 예시

### 15.1 상품 등록

```http
POST /api/products
Content-Type: application/json

{
  "sellerId": 1,
  "name": "후드티",
  "description": "따뜻한 검정색 후드티입니다.",
  "price": 39000
}
```

예상 응답:

```json
{
  "id": 1,
  "sellerId": 1,
  "sellerNickname": "멋쟁이",
  "name": "후드티",
  "description": "따뜻한 검정색 후드티입니다.",
  "price": 39000,
  "createdAt": "2026-05-21T12:00:00",
  "updatedAt": "2026-05-21T12:00:00"
}
```

---

### 15.2 상품 전체 조회

```http
GET /api/products
```

---

### 15.3 상품 단건 조회

```http
GET /api/products/1
```

---

### 15.4 상품 수정

```http
PATCH /api/products/1
Content-Type: application/json

{
  "name": "기모 후드티",
  "description": "따뜻한 기모 후드티입니다.",
  "price": 45000
}
```

---

### 15.5 상품 삭제

```http
DELETE /api/products/1
```

예상 응답:

```text
204 No Content
```

---

### 15.6 상품명 검색

```http
GET /api/products/search?keyword=후드티
```

---

### 15.7 상품 없음 예외 확인

```http
GET /api/products/999
```

예상 응답:

```json
{
  "code": "PRODUCT_NOT_FOUND",
  "message": "상품을 찾을 수 없습니다."
}
```

---

## 16. Codex 작업 지시 요약

Codex에게 다음 순서로 구현을 요청한다.

1. `domain` 패키지에 `Member`, `Product` Entity 생성
2. `repository` 패키지에 `MemberRepository`, `ProductRepository` 생성
3. `dto` 패키지에 `ProductCreateRequest`, `ProductUpdateRequest`, `ProductResponse` 생성
4. `exception` 패키지에 `ErrorCode`, `BusinessException`, `ErrorResponse`, `GlobalExceptionHandler` 생성
5. `service` 패키지에 `ProductService` 생성
6. `controller` 패키지에 `ProductController` 생성
7. `application.properties`에 MySQL 연결 정보 설정
8. Swagger에서 API 테스트
9. MySQL에 테스트용 Member 데이터 삽입
10. 상품 CRUD와 상품명 검색 API가 정상 동작하는지 확인

---

## 17. 구현 시 주의사항

- Java 패키지명에 하이픈을 쓰지 않는다.
  - 잘못된 예: `com.example.shop-app`
  - 올바른 예: `com.example.shopapp`
- Entity를 Controller에서 직접 반환하지 않는다.
- 요청 DTO와 응답 DTO를 분리한다.
- Service에서 예외 처리와 검증 로직을 담당한다.
- Controller는 HTTP 요청과 응답만 담당한다.
- 상품 등록 시 `sellerId`로 Member를 먼저 조회해야 한다.
- 존재하지 않는 회원이면 `MEMBER_NOT_FOUND`를 반환한다.
- 존재하지 않는 상품이면 `PRODUCT_NOT_FOUND`를 반환한다.
- 상품명, 상품 설명, 상품 가격 검증을 반드시 수행한다.
- 삭제 API는 성공 시 `204 No Content`를 반환하는 것이 좋다.
- `@Transactional`을 적절히 사용한다.
  - 조회: `@Transactional(readOnly = true)`
  - 등록/수정/삭제: `@Transactional`

---

## 18. 최종 완료 기준

다음 조건을 만족하면 과제 구현 완료로 본다.

- Spring Boot 프로젝트 이름이 `shop-app`이다.
- Java 17, Gradle을 사용한다.
- MySQL `shop_app` DB와 연결된다.
- `Member`, `Product` Entity가 존재한다.
- 상품 등록 API가 동작한다.
- 상품 전체 조회 API가 동작한다.
- 상품 단건 조회 API가 동작한다.
- 상품 수정 API가 동작한다.
- 상품 삭제 API가 동작한다.
- 상품명 검색 API가 동작한다.
- 예외 상황에서 지정된 에러 코드와 메시지가 반환된다.
- Swagger UI에서 API 문서를 확인할 수 있다.
