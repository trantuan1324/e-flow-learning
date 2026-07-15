# Coding Convention - E-Flow Learning Project

This document defines the coding standards, patterns, and architecture rules for the E-Flow Learning project, compiled based on the Course and Auth modules. All developers (and AI agents) must follow these guidelines strictly.

---

## 1. Project Architecture & Packages

The project uses a **modular, package-by-feature** structure. Code should be organized under `com.rabbyte.e_flow_learning`:

```
e_flow_learning
│
├── modules
│   ├── auth
│   ├── course
│   │   ├── controller
│   │   ├── domain
│   │   ├── dto
│   │   │   ├── request
│   │   │   └── response
│   │   ├── mapper
│   │   ├── repository
│   │   └── service
│   │       └── impl
│   └── user
│
└── shared
    ├── constant
    ├── domain
    ├── exception
    ├── response
    └── security
```

### Module Components Guidelines

- **`domain`**: JPA entities mapping database tables directly. No DTO leaks here.
- **`dto`**: Java `record` types under `dto.request` and `dto.response`.
- **`mapper`**: MapStruct mapper interfaces translating entities to/from DTOs.
- **`repository`**: JPA Spring Data Interfaces.
- **`service` / `service.impl`**: Business logic implementations. Interfaces go in `service`, implementations go in `service.impl`.
- **`controller`**: Web controllers handling request parsing, routing, and role validation.

---

## 2. Java Styles & Best Practices

### Data Types & Constraints

- **IDs**: Use `UUID` (version 7 style) or use numbers for auto generate Ids for primary keys, it's depent on migration file's description.
- **Monetary/Price fields**: **ALWAYS** use `java.math.BigDecimal` (JPA) and `NUMERIC(precision, scale)` (SQL, e.g., `NUMERIC(12, 2)`).
  - _Never_ use `float`, `double`, `FLOAT`, or `REAL` due to IEEE 754 rounding inaccuracies in financial arithmetic.
- **Date/Time**: Use `java.time.Instant` for absolute timestamps (auditing, tokens, etc.), and `java.time.LocalDateTime` for API response wrappers if local formatting is desired.

### Lombok Usage

- Use Lombok annotations to reduce boilerplate: `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@RequiredArgsConstructor`, `@Slf4j`, and `@Builder` (where appropriate).
- Avoid using `@Data` on JPA Entities as it overrides `hashCode`/`equals` in ways that can break lazy loading and Hibernate caching. Use `@Getter` and `@Setter` explicitly on Entities instead.

### Import Style

- **Imports over Fully-Qualified Names**: Always import types explicitly using `import` statements at the top of the file rather than using fully-qualified names in the code body (e.g. use `Collections` instead of `java.util.Collections`, `Collectors` instead of `java.util.stream.Collectors`, `List` instead of `java.util.List`). This keeps the code clean, readable, and consistent. Fully-qualified names should only be used to resolve class name conflicts (e.g., when using both `java.util.Date` and `java.sql.Date` in the same file).

---

## 3. Naming Conventions

All code artifacts must follow consistent, industry-standard naming conventions to maintain project coherence.

### Classes & Interfaces

- **Classes**: Always use `PascalCase`. Use descriptive nouns (e.g. `SecurityConfig`, `JwtAuthenticationFilter`).
- **Interfaces**: Always use `PascalCase`. Do **NOT** prefix interfaces with `I` (e.g., use `CourseService`, never `ICourseService`).
- **Service Implementations**: Suffix with `Impl` (e.g. `CourseServiceImpl`).
- **Repositories**: Suffix with `Repository` (e.g. `CourseRepository`, `UserRepository`).
- **Controllers**: Suffix with `Controller` (e.g. `CourseController`, `InstructorCourseController`).
- **Mappers**: Suffix with `Mapper` (e.g. `CourseMapper`).
- **Exceptions**: Suffix with `Exception` (e.g. `ForbiddenException`, `ConflictException`).

### Entities (JPA models)

- Always use `PascalCase`, singular nouns representing a single row/object (e.g. `Course`, `User`, `RefreshToken`). Never use plural nouns (e.g., `Courses`, `Users`).

### DTOs (Java Records)

- Always use `PascalCase` records representing request or response payloads.
- **Request DTOs**: Suffix with `Request` (e.g. `CreateCourseRequest`, `UpdateCourseRequest`, `LoginRequest`).
- **Response DTOs**: Suffix with `Response` (e.g. `CourseResponse`, `UserResponse`, `AuthResponse`).

### Methods

- Always use `camelCase`.
- **Services/Controllers**: Use descriptive `verb + noun` names (e.g. `createCourse`, `deleteCourse`, `getCourseById`, `publishCourse`).
- **Mappers**: Use `to` + TargetDTO format (e.g. `toCourseResponse`).
- **Repositories**: Follow Spring Data JPA query creation rules (e.g. `findAllByStatus`, `findAllByUser_Id`, `findByEmail`).

### Variables & Fields

- **Instance/Local variables**: Always use `camelCase`. Use descriptive nouns (e.g. `courseId`, `currentUser`, `savedCourse`). Do not use single-letter variables (e.g., `c`, `u`) unless in standard loop counters or stream/lambda operations.
- **Constants (static final)**: Always use `UPPER_SNAKE_CASE` (e.g. `ROLE_PREFIX`, `ACCESS_TOKEN_EXPIRATION`).

### Enums & Enum Constants

- **Enum types**: Always use `PascalCase` (e.g. `CourseStatus`, `Role`, `Provider`).
- **Enum values/constants**: Always use `UPPER_SNAKE_CASE` (e.g. `DRAFT`, `PUBLISHED`, `ARCHIVED`, `INSTRUCTOR`, `STUDENT`).

### Database Objects (SQL schema)

- **Tables**: Plural nouns in `snake_case` (e.g. `courses`, `users`, `refresh_tokens`).
- **Columns**: `snake_case` (e.g. `instructor_id`, `thumbnail_url`, `created_at`).
- **Foreign Key Columns**: Referenced singular table name + `_id` (e.g. `instructor_id` referencing table `users`).

---

## 4. Database & JPA Rules

### JPA Entities

- All JPA entities must extend `BaseEntity` (inherits `createdAt` and `updatedAt` tracking).
- Configure table and column names explicitly using `@Table` and `@Column` (names in `snake_case`):
  ```java
  @Column(name = "thumbnail_url")
  private String thumbnailUrl;
  ```
- **Fetch Types**: Set all relationships (`@ManyToOne`, `@OneToOne`, etc.) to `FetchType.LAZY` by default to prevent Hibernate N+1 select performance issues.
- **Enums**: Map enums as string types in the database using:
  ```java
  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM) // If PostgreSQL enum types are defined
  private CourseStatus status;
  ```

### Database Migrations

- Manage database changes exclusively via Flyway migration scripts under `src/main/resources/db/migration`.
- Migration filenames must follow the pattern `V<Number>__<description>.sql`.
- Write safe, idempotent migrations using `CREATE TABLE IF NOT EXISTS` or `CREATE INDEX IF NOT EXISTS`.

---

## 5. API & Controller Design

### Endpoint Mappings

- Always prefix endpoints with `/api/v1/`.
- Keep controller routing clean and RESTful:
  - `POST /api/v1/resources` -> Create resource
  - `PUT /api/v1/resources/{id}` -> Update resource
  - `DELETE /api/v1/resources/{id}` -> Delete resource
  - `GET /api/v1/resources` -> Retrieve list (must be pageable)
  - `GET /api/v1/resources/{id}` -> Retrieve detailed item
  - `PATCH /api/v1/resources/{id}/action` -> Trigger partial updates or status changes (e.g. `/publish`, `/archive`)

### Request Validation

- Validate input DTOs at the controller layer using `@Valid` on `@RequestBody`.
- Use Jakarta validation annotations on request records:

  ```java
  public record CreateCourseRequest(
      @NotBlank(message = "Title is required")
      @Size(max = 255)
      String title,

      @NotNull(message = "Price is required")
      @DecimalMin(value = "0.0", message = "Price must not be negative")
      BigDecimal price
  ) {}
  ```

### Response Wrapper

- Every controller endpoint must return `ApiResponse<T>`:
  - **Success**: `ApiResponse.success(data)` or `ApiResponse.success("Message", data)`
  - **Error**: Handled transparently by `GlobalExceptionHandle`.

### Pagination

- **List endpoints must always be paginated** to avoid returning large amounts of data at once.
- Accept a `Pageable` argument in controller methods, and let Spring automatically inject pagination params (`?page=0&size=10&sort=createdAt,desc`).

---

## 6. Security & Authorization

### Role & Endpoint Authorization

- Enable method security with `@EnableMethodSecurity` in `SecurityConfig`.
- Use `@PreAuthorize` on controller mappings to verify roles/authorities:
  ```java
  @PostMapping
  @PreAuthorize("hasAuthority('INSTRUCTOR')")
  public ApiResponse<CourseResponse> createCourse(...)
  ```
- Obtain the current authenticated principal (which is a lightweight `User` object created by the `JwtAuthenticationFilter`) using `@AuthenticationPrincipal User currentUser`.

### Ownership & Resource Checks

- Role authorization is not enough for state-modifying actions. **Always check resource ownership** in the service layer:
  ```java
  private void checkOwnership(Course course, User currentUser) {
      if (!course.getUser().getId().equals(currentUser.getId())) {
          throw new ForbiddenException("You do not have permission to modify this resource");
      }
  }
  ```

### Visibility Rules

- Non-published resources (e.g., `DRAFT` status) must not be accessible to anyone except the owner (instructor) and `ADMIN` users. If an unauthorized user attempts to fetch a draft resource by ID, throw a `ResourceNotFoundException` (rather than a `ForbiddenException`) to prevent data leaking.

---

## 7. Exception Handling

### Centralized Exceptions

- Define custom business exceptions by extending `RuntimeException` (avoid checked exceptions):
  - `ResourceNotFoundException` -> HTTP 404
  - `ConflictException` -> HTTP 409
  - `ForbiddenException` -> HTTP 403
  - `InvalidCredentialsException` -> HTTP 401
- Register handlers for all custom exceptions (and Spring Security's `AccessDeniedException` / validation exceptions) inside `GlobalExceptionHandle` to guarantee unified JSON error responses:
  ```json
  {
    "success": false,
    "message": "Detailed error message",
    "data": null,
    "timestamp": "2026-06-29T00:45:00"
  }
  ```

---

## 8. Transaction Management

- Annotate service implementation classes with `@Transactional(readOnly = true)`. This optimizes read operations and database connection usage.
- Explicitly add `@Transactional` (without `readOnly`) on service methods that modify data (create, update, delete, patch status).

---

## 9. Logging

- Add `@Slf4j` to service and controller implementations.
- **Log Levels**:
  - `log.debug(...)`: For verbose tracing (e.g. entry/exit of service operations, transient variables).
  - `log.info(...)`: For significant business events (e.g. successful login, payment processing).
  - `log.error(...)`: For exceptional errors and stack traces.
- **IMPORTANT**: Must not leak any sensitive information (e.g., passwords, personal data, tokens, Personal Data (PII), etc.) in logs. Passwords must **never** appear at info logs, even masked.

---

## 10. Testing Standards

- **Unit Testing**: Unit test service classes using Mockito (`@ExtendWith(MockitoExtension.class)`). Do not load Spring context.
- **Controller Testing**: Test RestControllers in isolation using **MockMvc standalone setup**.
  - Inject mocks manually.
  - Setup a custom `HandlerMethodArgumentResolver` to mock `@AuthenticationPrincipal` behavior (avoids loading Spring Security configuration, speeding up tests significantly).
  - _Jackson Warning_: When testing endpoints returning pages, construct `PageImpl` with a valid `PageRequest` (e.g., `PageRequest.of(0, 10)`) rather than unpaged, to prevent Jackson serialization errors on `getOffset()`.
- **Test Structuring & Display Names**:
  - Use JUnit 5's `@Nested` annotation to group tests logically by service method/endpoint (e.g., `class EnrollTests`, `class GetByIdTests`).
  - **Sequential Case Numbering**: Every test case must have a `@DisplayName` prefix matching the format `"Case X: [Test Description]"` (e.g., `"Case 10: Very small positive price (0.01) should be treated as paid"`), with numbers increasing sequentially across all nested groups.
- **Deep Verification**:
  - Do not just assert that a save method "runs without exception."
  - For creation/update operations, always use `ArgumentCaptor<T>` on the repository's `save` or `saveAndFlush` methods to intercept the entity and verify its state (e.g., status, audit timestamps, foreign key links, and price details).
- **BigDecimal Testing**:
  - When testing boundary conditions for money or prices, write dedicated tests for scale mismatch (e.g., verifying that price `new BigDecimal("0.00")` is correctly treated as zero via `compareTo` instead of `equals`) and small fractional values (e.g., `0.01` to test minimal non-zero boundaries).

## 11. Concurrency & Race Condition Standards

- **Avoid Check-then-Insert**: Do not check for resource existence/duplicates at the application level (e.g., calling `existsBy...`) right before inserting, as this creates a race condition.
- **Atomic Database Constraints**: Rely on unique indexes or constraints in the database.
- **Save and Flush**: When catching database-level integrity violations inside the service (e.g., duplicate key errors), use `repository.saveAndFlush(entity)` inside a try-catch block to force the database write immediately. Catch `org.springframework.dao.DataIntegrityViolationException` and translate it into a clean, custom business exception (e.g., `DuplicateEnrollmentException`).

## 12. Others

- Using English for comments in file code.
