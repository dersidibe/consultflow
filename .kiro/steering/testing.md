# ConsultFlow - Testing Steering Document

## Testing Philosophy

1. **Test Pyramid** - Many unit tests, fewer integration tests, minimal E2E tests
2. **Test Behavior, Not Implementation** - Focus on what the code does, not how
3. **Fast Feedback** - Unit tests < 100ms, Integration tests < 5s, E2E < 30s
4. **Deterministic** - No flaky tests, no external dependencies in unit tests
5. **Isolation** - Tests don't share state, can run in parallel
6. **Living Documentation** - Tests describe expected behavior

---

## Backend Testing Strategy

### Test Layers

```
┌─────────────────────────────────────────────┐
│           E2E Tests (Playwright)            │  Few, critical user journeys
├─────────────────────────────────────────────┤
│      Integration Tests (Spring + Testcontainers) │  Repository, Service, Controller
├─────────────────────────────────────────────┤
│           Unit Tests (JUnit 5 + Mockito)    │  Many, domain logic, pure functions
└─────────────────────────────────────────────┘
```

### 1. Unit Tests (Domain Layer)

**Target**: Domain entities, value objects, domain services, business rules
**Tools**: JUnit 5, Mockito, AssertJ
**Spring Context**: No (plain Java)
**Speed**: < 10ms per test

```java
// Domain Entity Test
class ProjectTest {
    
    @Test
    void shouldCreateProjectWithValidData() {
        var clientId = ClientId.generate();
        var pmId = UserId.generate();
        
        var project = Project.create(
            "ERP Implementation",
            ProjectReference.of("PRJ-2024-001"),
            clientId,
            pmId,
            Money.euros(new BigDecimal("500000")),
            LocalDate.now().plusDays(30)
        );
        
        assertThat(project.getName()).isEqualTo("ERP Implementation");
        assertThat(project.getStatus()).isEqualTo(ProjectStatus.DRAFT);
        assertThat(project.getProgressPercentage()).isZero();
        assertThat(project.getDomainEvents()).hasSize(1)
            .first().isInstanceOf(ProjectCreatedEvent.class);
    }
    
    @Test
    void shouldNotAllowTransitionFromCompletedToInProgress() {
        var project = ProjectMother.completed();
        
        assertThatThrownBy(() -> project.changeStatus(ProjectStatus.IN_PROGRESS))
            .isInstanceOf(BusinessRuleViolationException.class)
            .hasMessageContaining("Cannot transition from COMPLETED to IN_PROGRESS");
    }
    
    @Test
    void shouldCalculateWeightedProgress() {
        var project = ProjectMother.withTasks(
            TaskMother.create(estimatedHours(80), completion(100)),  // Done
            TaskMother.create(estimatedHours(20), completion(0))     // Not started
        );
        
        // Weighted: (80*100 + 20*0) / 100 = 80%
        assertThat(project.calculateProgress()).isEqualTo(Percentage.of(80));
    }
}

// Value Object Test
class MoneyTest {
    
    @Test
    void shouldAddSameCurrency() {
        var m1 = Money.euros("100.50");
        var m2 = Money.euros("50.25");
        
        assertThat(m1.add(m2)).isEqualTo(Money.euros("150.75"));
    }
    
    @Test
    void shouldRejectDifferentCurrency() {
        var m1 = Money.euros("100");
        var m2 = Money.dollars("50");
        
        assertThatThrownBy(() -> m1.add(m2))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Currency mismatch");
    }
    
    @Test
    void shouldEnforceScale() {
        assertThatThrownBy(() -> Money.euros("10.123"))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
```

### 2. Integration Tests (Application + Infrastructure)

**Target**: Repository implementations, Application services, REST Controllers
**Tools**: JUnit 5, Spring Boot Test, Testcontainers (PostgreSQL), MockMvc
**Spring Context**: Yes (full or sliced)
**Speed**: < 5s per test class

#### Repository Tests
```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@Import(TestcontainersConfiguration.class)
@Testcontainers
class JpaProjectRepositoryIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
        .withDatabaseName("consultflow_test")
        .withUsername("test")
        .withPassword("test");
    
    @DynamicPropertySource
    static void configure(DataSourceProperties properties) {
        properties.setUrl(postgres.getJdbcUrl());
        properties.setUsername(postgres.getUsername());
        properties.setPassword(postgres.getPassword());
    }
    
    @Autowired
    private JpaProjectRepository repository;
    
    @Autowired
    private TestEntityManager em;
    
    private TenantId tenantId;
    private Project project;
    
    @BeforeEach
    void setUp() {
        tenantId = TenantId.generate();
        project = ProjectMother.create(tenantId);
        TenantContext.setTenantId(tenantId);
    }
    
    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }
    
    @Test
    void shouldSaveAndFindProjectById() {
        repository.save(project);
        
        var found = repository.findById(project.getId());
        
        assertThat(found).isPresent()
            .get()
            .extracting(Project::getName, Project::getStatus)
            .containsExactly("ERP Implementation", ProjectStatus.DRAFT);
    }
    
    @Test
    void shouldNotFindProjectFromOtherTenant() {
        var otherTenant = TenantId.generate();
        var otherProject = ProjectMother.create(otherTenant);
        em.persistAndFlush(mapper.toEntity(otherProject));
        
        repository.save(project);
        
        var found = repository.findById(otherProject.getId());
        
        assertThat(found).isEmpty();  // Tenant isolation!
    }
    
    @Test
    void shouldFindOnlyCurrentTenantProjects() {
        var otherTenant = TenantId.generate();
        em.persistAndFlush(mapper.toEntity(ProjectMother.create(otherTenant)));
        em.persistAndFlush(mapper.toEntity(ProjectMother.create(otherTenant)));
        
        repository.save(project);
        repository.save(ProjectMother.create(tenantId));
        
        var found = repository.findAllByTenantId(tenantId);
        
        assertThat(found).hasSize(2);
    }
}
```

#### Application Service Tests
```java
@SpringBootTest
@Testcontainers
@AutoConfigureTestDatabase(replace = Replace.NONE)
class ProjectApplicationServiceIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");
    
    @DynamicPropertySource
    static void configure(DataSourceProperties properties) { ... }
    
    @Autowired
    private ProjectApplicationService projectService;
    
    @Autowired
    private ClientRepository clientRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    private TenantId tenantId;
    private UserId pmId;
    private ClientId clientId;
    
    @BeforeEach
    void setUp() {
        tenantId = TenantId.generate();
        TenantContext.setTenantId(tenantId);
        
        var pm = UserMother.create(tenantId);
        pmId = userRepository.save(pm).getId();
        
        var client = ClientMother.create(tenantId);
        clientId = clientRepository.save(client).getId();
    }
    
    @AfterEach
    void tearDown() { TenantContext.clear(); }
    
    @Test
    void shouldCreateProjectAndPublishEvent() {
        var command = CreateProjectCommand.builder()
            .tenantId(tenantId)
            .actorId(pmId)
            .name("ERP Implementation")
            .reference("PRJ-2024-001")
            .clientId(clientId)
            .projectManagerId(pmId)
            .budget(Money.euros("500000"))
            .startDate(LocalDate.now().plusDays(30))
            .build();
        
        var dto = projectService.createProject(command);
        
        assertThat(dto.name()).isEqualTo("ERP Implementation");
        assertThat(dto.status()).isEqualTo(ProjectStatus.DRAFT);
        
        // Verify event published (using ApplicationEventPublisher test spy)
        verify(eventPublisher).publish(argThat(e -> 
            e instanceof ProjectCreatedEvent &&
            ((ProjectCreatedEvent) e).projectId().equals(dto.id())
        ));
    }
    
    @Test
    void shouldRejectCreationWithoutPermission() {
        var otherUser = UserMother.create(tenantId);
        userRepository.save(otherUser);
        
        var command = CreateProjectCommand.builder()
            .tenantId(tenantId)
            .actorId(otherUser.getId())  // Not a PM
            .name("Test")
            .clientId(clientId)
            .build();
        
        assertThatThrownBy(() -> projectService.createProject(command))
            .isInstanceOf(UnauthorizedAccessException.class);
    }
}
```

#### Controller Tests (MockMvc)
```java
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@AutoConfigureTestDatabase(replace = Replace.NONE)
class ProjectControllerIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private JwtTokenProvider tokenProvider;
    
    private String pmToken;
    private String consultantToken;
    private TenantId tenantId;
    private ProjectId projectId;
    
    @BeforeEach
    void setUp() {
        tenantId = TenantId.generate();
        TenantContext.setTenantId(tenantId);
        
        var pm = UserMother.withRoles(tenantId, "PROJECT_MANAGER");
        pmToken = tokenProvider.generateAccessToken(pm);
        
        var consultant = UserMother.withRoles(tenantId, "CONSULTANT");
        consultantToken = tokenProvider.generateAccessToken(consultant);
        
        var project = ProjectMother.create(tenantId);
        projectId = projectRepository.save(project).getId();
    }
    
    @AfterEach
    void tearDown() { TenantContext.clear(); }
    
    @Test
    void shouldReturnProjectForAuthorizedUser() throws Exception {
        mockMvc.perform(get("/api/v1/projects/{id}", projectId)
                .header("Authorization", "Bearer " + pmToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(projectId.toString()))
            .andExpect(jsonPath("$.name").value("ERP Implementation"));
    }
    
    @Test
    void shouldReturn403ForUnauthorizedUser() throws Exception {
        mockMvc.perform(get("/api/v1/projects/{id}", projectId)
                .header("Authorization", "Bearer " + consultantToken))
            .andExpect(status().isForbidden());
    }
    
    @Test
    void shouldReturn404ForOtherTenantProject() throws Exception {
        var otherTenant = TenantId.generate();
        var otherProject = projectRepository.save(ProjectMother.create(otherTenant)).getId();
        
        mockMvc.perform(get("/api/v1/projects/{id}", otherProject)
                .header("Authorization", "Bearer " + pmToken))
            .andExpect(status().isNotFound());  // Not 403 - don't leak existence
    }
}
```

### 3. Critical Integration Tests (Tenant Isolation)

**MANDATORY** - Every tenant-owned entity must have these tests:

```java
@SpringBootTest
@Testcontainers
@AutoConfigureTestDatabase(replace = Replace.NONE)
class TenantIsolationIntegrationTest {
    
    @Test
    void tenantACannotAccessTenantBClients() { ... }
    
    @Test
    void tenantACannotAccessTenantBProjects() { ... }
    
    @Test
    void tenantACannotAccessTenantBDocuments() { ... }
    
    @Test
    void tenantACannotAccessTenantBInvoices() { ... }
    
    @Test
    void tenantACannotAccessTenantBOpportunities() { ... }
    
    @Test
    void tenantACannotAccessTenantBDiagnostics() { ... }
    
    @Test
    void clientUserCannotAccessFinancialData() { ... }
    
    @Test
    void revokedRefreshTokenCannotBeReused() { ... }
    
    @Test
    void userWithoutPermissionCannotModifyProject() { ... }
    
    @Test
    void platformAdminCanAccessAllTenants() { ... }
}
```

### 4. Architecture Tests (ArchUnit)

```java
@AnalyzeClasses(packages = "com.consultflow")
class ArchitectureTest {
    
    @ArchTest
    static final ArchRule domainLayerHasNoSpringDependencies = noClasses()
        .that().resideInAPackage("..domain..")
        .should().dependOnClassesThat()
        .haveNameMatching("org.springframework.*")
        .because("Domain layer must be framework-agnostic");
    
    @ArchTest
    static final ArchRule applicationLayerDoesNotDependOnPresentation = noClasses()
        .that().resideInAPackage("..application..")
        .should().dependOnClassesThat()
        .resideInAPackage("..presentation..")
        .because("Application layer must not depend on controllers");
    
    @ArchTest
    static final ArchRule modulesDoNotAccessOtherModulesInfrastructure = noClasses()
        .that().resideInAPackage("..infrastructure..")
        .should().accessClassesThat()
        .resideInAPackage("..*.infrastructure..")
        .andShould().notAccessClassesThat()
        .resideInAPackage("..othermodule.infrastructure..")
        .because("Modules must not access each other's infrastructure");
    
    @ArchTest
    static final ArchRule repositoriesAreInInfrastructure = classes()
        .that().haveSimpleNameEndingWith("Repository")
        .and().areInterfaces()
        .should().resideInAPackage("..domain..")
        .because("Repository interfaces belong in domain layer");
    
    @ArchTest
    static final ArchRule jpaRepositoriesAreInInfrastructure = classes()
        .that().haveSimpleNameEndingWith("JpaRepository")
        .should().resideInAPackage("..infrastructure..")
        .because("JPA implementations belong in infrastructure");
    
    @ArchTest
    static final ArchRule entitiesAreInDomain = classes()
        .that().areAnnotatedWith(Entity.class)
        .should().resideInAPackage("..domain..")
        .because("JPA entities should be in domain (or infrastructure for persistence-only)");
    
    @ArchTest
    static final ArchRule controllersAreInPresentation = classes()
        .that().areAnnotatedWith(RestController.class)
        .should().resideInAPackage("..presentation..")
        .because("Controllers belong in presentation layer");
    
    @ArchTest
    static final ArchRule domainServicesAreAnnotated = classes()
        .that().resideInAPackage("..domain..")
        .and().haveSimpleNameEndingWith("DomainService")
        .should().beAnnotatedWith(DomainService.class)
        .because("Domain services must be marked");
    
    @ArchTest
    static final ArchRule applicationServicesAreAnnotated = classes()
        .that().resideInAPackage("..application..")
        .and().haveSimpleNameEndingWith("ApplicationService")
        .should().beAnnotatedWith(ApplicationService.class)
        .because("Application services must be marked");
    
    @ArchTest
    static final ArchRule noPublicFieldsInDomain = noFields()
        .that().arePublic()
        .and().areDeclaredInClassesThat().resideInAPackage("..domain..")
        .should().beFinal()
        .because("Domain classes should not have mutable public fields");
}
```

### 5. Financial Calculation Tests

```java
class ProfitabilityCalculatorTest {
    
    @Test
    void shouldCalculateGrossMarginCorrectly() {
        var revenue = Money.euros("100000");
        var consultantCosts = Money.euros("45000");
        var operationalExpenses = Money.euros("15000");
        
        var result = calculator.calculate(revenue, consultantCosts, operationalExpenses);
        
        assertThat(result.grossMargin()).isEqualTo(Money.euros("40000"));  // 100k - 45k - 15k
        assertThat(result.grossMarginPercentage()).isEqualTo(Percentage.of(40));
    }
    
    @Test
    void shouldHandleZeroRevenue() {
        var result = calculator.calculate(Money.ZERO_EUR, Money.euros("10000"), Money.ZERO_EUR);
        
        assertThat(result.grossMargin()).isEqualTo(Money.euros("-10000"));
        assertThat(result.grossMarginPercentage()).isEqualTo(Percentage.ZERO);  // Or N/A
    }
    
    @Test
    void shouldUseBankersRounding() {
        // 100 / 3 = 33.333... → 33.33 (HALF_EVEN)
        var result = Money.euros("100").divide(3);
        
        assertThat(result.amount()).isEqualByComparingTo("33.33");
    }
}
```

---

## Frontend Testing Strategy

### Test Layers

```
┌─────────────────────────────────────────────┐
│         E2E Tests (Playwright)              │  Critical user journeys
├─────────────────────────────────────────────┤
│      Component Tests (Vitest + RTL)         │  Feature components, forms
├─────────────────────────────────────────────┤
│         Unit Tests (Vitest)                 │  Hooks, utilities, pure functions
└─────────────────────────────────────────────┘
```

### 1. Unit Tests (Hooks, Utils)

```typescript
// hooks/useProjects.test.ts
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { renderHook, waitFor } from '@testing-library/react';
import { useProjects } from './useProjects';
import { apiClient } from '@/services/api/client';

vi.mock('@/services/api/client');

describe('useProjects', () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it('should fetch projects', async () => {
    const mockProjects = [
      { id: '1', name: 'Project A', status: 'IN_PROGRESS' },
      { id: '2', name: 'Project B', status: 'PLANNING' },
    ];
    
    vi.mocked(apiClient.get).mockResolvedValue({ data: mockProjects });

    const { result } = renderHook(() => useProjects());
    
    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    
    expect(result.current.data).toHaveLength(2);
    expect(result.current.data[0].name).toBe('Project A');
  });

  it('should handle error', async () => {
    vi.mocked(apiClient.get).mockRejectedValue(new Error('Network error'));

    const { result } = renderHook(() => useProjects());
    
    await waitFor(() => expect(result.current.isError).toBe(true));
    
    expect(result.current.error).toBeDefined();
  });
});
```

### 2. Component Tests (React Testing Library)

```typescript
// components/forms/ProjectForm.test.tsx
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ProjectForm } from './ProjectForm';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';

const mockOnSubmit = vi.fn();

const renderForm = (defaultValues?: Partial<ProjectFormData>) => {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false }}});
  
  return render(
    <QueryClientProvider client={queryClient}>
      <ProjectForm defaultValues={defaultValues} onSubmit={mockOnSubmit} />
    </QueryClientProvider>
  );
};

describe('ProjectForm', () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it('renders all fields', () => {
    renderForm();
    
    expect(screen.getByLabelText('Project Name')).toBeInTheDocument();
    expect(screen.getByLabelText('Client')).toBeInTheDocument();
    expect(screen.getByLabelText('Start Date')).toBeInTheDocument();
    expect(screen.getByLabelText('Budget')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Save' })).toBeInTheDocument();
  });

  it('validates required fields', async () => {
    renderForm();
    
    await userEvent.click(screen.getByRole('button', { name: 'Save' }));
    
    await waitFor(() => {
      expect(screen.getByText('Project name is required')).toBeInTheDocument();
      expect(screen.getByText('Client is required')).toBeInTheDocument();
    });
    
    expect(mockOnSubmit).not.toHaveBeenCalled();
  });

  it('submits valid form', async () => {
    const user = userEvent.setup();
    renderForm({
      clientId: 'client-1',
      startDate: new Date('2024-01-15'),
    });
    
    await user.type(screen.getByLabelText('Project Name'), 'ERP Implementation');
    await user.selectOptions(screen.getByLabelText('Client'), 'client-1');
    await user.click(screen.getByRole('button', { name: 'Save' }));
    
    await waitFor(() => {
      expect(mockOnSubmit).toHaveBeenCalledWith(
        expect.objectContaining({
          name: 'ERP Implementation',
          clientId: 'client-1',
        })
      );
    });
  });
});
```

### 3. E2E Tests (Playwright)

```typescript
// e2e/project-management.spec.ts
import { test, expect } from '@playwright/test';

test.describe('Project Management', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/login');
    await page.fill('[name="email"]', 'pm@consultflow.com');
    await page.fill('[name="password"]', 'password123');
    await page.click('button[type="submit"]');
    await expect(page).toHaveURL('/dashboard');
  });

  test('create project from opportunity', async ({ page }) => {
    // Navigate to opportunity
    await page.goto('/opportunities/opp-123');
    
    // Click convert to project
    await page.click('[data-testid="convert-to-project"]');
    
    // Fill project details
    await page.fill('[name="name"]', 'ERP Implementation Phase 2');
    await page.fill('[name="reference"]', 'PRJ-2024-045');
    await page.selectOption('[name="projectManagerId"]', 'user-456');
    
    // Submit
    await page.click('button[type="submit"]');
    
    // Verify redirect to project detail
    await expect(page).toHaveURL(/\/projects\/[a-f0-9-]+/);
    await expect(page.locator('h1')).toContainText('ERP Implementation Phase 2');
  });

  test('project kanban board - move task', async ({ page }) => {
    await page.goto('/projects/proj-123/kanban');
    
    // Drag task from TODO to IN_PROGRESS
    const taskCard = page.locator('[data-testid="task-task-123"]');
    const inProgressColumn = page.locator('[data-testid="column-IN_PROGRESS"]');
    
    await taskCard.dragTo(inProgressColumn);
    
    // Verify status updated
    await expect(page.locator('[data-testid="task-task-123"]')).toHaveAttribute('data-status', 'IN_PROGRESS');
  });

  test('financial dashboard shows correct data', async ({ page }) => {
    await page.goto('/finance/dashboard');
    
    // Wait for data to load
    await expect(page.locator('[data-testid="total-revenue"]')).toBeVisible();
    
    // Verify numbers match expected format
    const revenue = await page.locator('[data-testid="total-revenue"]').textContent();
    expect(revenue).toMatch(/€\s?[\d.,]+/);
  });
});
```

---

## Test Data Management

### Test Data Builders (Mother Pattern)

```java
// Domain test builders
public class ProjectMother {
    
    public static Project create(TenantId tenantId) {
        return Project.create(
            "Test Project",
            ProjectReference.of("PRJ-TEST-001"),
            ClientId.generate(),
            UserId.generate(),
            Money.euros("100000"),
            LocalDate.now().plusMonths(3)
        );
    }
    
    public static Project withTasks(TenantId tenantId, Task... tasks) {
        var project = create(tenantId);
        for (var task : tasks) {
            project.addTask(task);
        }
        return project;
    }
    
    public static Project completed() {
        var project = create(TenantId.generate());
        project.changeStatus(ProjectStatus.COMPLETED);
        project.setActualEndDate(LocalDate.now());
        return project;
    }
}

// Persistence test builders (for integration tests)
public class ProjectEntityMother {
    
    public static ProjectEntity create(TenantId tenantId) {
        return ProjectEntity.builder()
            .id(UUID.randomUUID())
            .tenantId(tenantId.value())
            .clientId(UUID.randomUUID())
            .name("Test Project")
            .reference("PRJ-TEST-001")
            .status(ProjectStatus.DRAFT)
            .budget(new BigDecimal("100000"))
            .currency("EUR")
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .version(0L)
            .build();
    }
}
```

### Test Fixtures (JSON)

```json
// test/fixtures/project-create-request.json
{
  "name": "ERP Implementation",
  "reference": "PRJ-2024-001",
  "clientId": "client-uuid",
  "projectManagerId": "user-uuid",
  "budget": { "amount": "500000.00", "currency": "EUR" },
  "startDate": "2024-02-01",
  "plannedEndDate": "2024-08-01"
}
```

---

## CI/CD Integration

### GitHub Actions Workflow

```yaml
# .github/workflows/backend-tests.yml
name: Backend Tests

on: [push, pull_request]

jobs:
  unit-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: maven
      - run: mvn test -DskipITs
      
  integration-tests:
    runs-on: ubuntu-latest
    services:
      postgres:
        image: postgres:16-alpine
        env:
          POSTGRES_DB: consultflow_test
          POSTGRES_USER: test
          POSTGRES_PASSWORD: test
        ports: [5432:5432]
        options: >-
          --health-cmd "pg_isready -U test"
          --health-interval 10s
          --health-timeout 5s
          --health-retries 5
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: maven
      - run: mvn verify -DskipUTs
      
  archunit-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: maven
      - run: mvn test -Dtest=*ArchitectureTest
```

```yaml
# .github/workflows/frontend-tests.yml
name: Frontend Tests

on: [push, pull_request]

jobs:
  typecheck-lint:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: '20'
          cache: 'npm'
      - run: npm ci
      - run: npm run typecheck
      - run: npm run lint
      
  unit-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: '20'
          cache: 'npm'
      - run: npm ci
      - run: npm run test -- --run
      
  e2e-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: '20'
          cache: 'npm'
      - run: npm ci
      - run: npm run build
      - run: npx playwright install --with-deps chromium
      - run: npm run test:e2e
```

---

## Coverage Requirements

| Layer | Target | Enforced |
|-------|--------|----------|
| Domain Unit Tests | 90% | Yes (fail build < 80%) |
| Application Integration Tests | 80% | Yes (fail build < 70%) |
| Controller Integration Tests | 70% | Advisory |
| Frontend Unit/Component | 70% | Advisory |
| E2E Critical Paths | 100% | Manual verification |

### Critical Paths (Must Have Tests)
1. Authentication flow (login, refresh, logout)
2. Tenant isolation (all entities)
3. Authorization (all permissions)
4. Financial calculations
5. Project lifecycle transitions
6. Invoice generation and payment
6. Document upload/download authorization
7. User invitation and role assignment

---

## Test Execution Commands

### Backend
```bash
# Unit tests only
mvn test -DskipITs

# Integration tests only
mvn verify -DskipUTs

# All tests
mvn verify

# Specific test class
mvn test -Dtest=ProjectApplicationServiceIntegrationTest

# With coverage
mvn verify jacoco:report

# Architecture tests
mvn test -Dtest=*ArchitectureTest
```

### Frontend
```bash
# Type checking
npm run typecheck

# Linting
npm run lint

# Unit tests
npm run test -- --run

# Unit tests with coverage
npm run test:coverage

# E2E tests
npm run test:e2e

# E2E with UI
npm run test:e2e:ui
```

---

## Anti-Patterns to Avoid

| Anti-Pattern | Solution |
|--------------|----------|
| Testing implementation details | Test public behavior, not private methods |
| Shared test state | Fresh database per test, `@DirtiesContext` if needed |
| Flaky tests (timing, order) | Deterministic data, explicit waits, no `Thread.sleep` |
| Over-mocking in integration tests | Use real DB, mock only external services |
| Testing framework, not code | Don't test Spring/JPA/Hibernate behavior |
| Large test methods | One assertion per test, descriptive names |
| Ignoring tenant isolation | Every integration test verifies tenant context |
| No negative tests | Test 403, 404, validation errors, business rule violations |