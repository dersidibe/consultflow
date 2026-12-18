# ConsultFlow - Coding Standards Steering Document

## General Principles

1. **Readability > Cleverness** - Code is read more than written
2. **Explicit > Implicit** - Favor clarity over magic
3. **Consistency > Personal Preference** - Follow project conventions
4. **Type Safety** - Leverage compiler, avoid `any`, `Object`, raw types
5. **Fail Fast** - Validate early, throw meaningful exceptions
6. **Single Responsibility** - Classes, methods, components do one thing

---

## Java Standards (Backend)

### Version & Language Features
- **Java 21 LTS** - Use records, pattern matching, sealed classes, virtual threads
- **Preview features disabled** - Stable only
- **Target bytecode version**: 21

### Package Structure
```
com.consultflow
  .shared.<layer>           # Shared kernel
  .<module>.<layer>         # Module-specific (domain, application, infrastructure, presentation)
```

### Naming Conventions

| Element | Convention | Example |
|---------|------------|---------|
| Packages | lowercase, singular | `com.consultflow.projects.domain` |
| Classes/Interfaces | PascalCase | `Project`, `ProjectRepository` |
| Records | PascalCase | `ProjectReference`, `Money` |
| Enums | PascalCase, singular | `ProjectStatus`, `TaskPriority` |
| Methods | camelCase | `calculateProgress()`, `findById()` |
| Fields/Variables | camelCase | `projectName`, `estimatedHours` |
| Constants | UPPER_SNAKE_CASE | `MAX_PROJECT_DURATION_DAYS` |
| Test Classes | `*Test` (unit), `*IntegrationTest` | `ProjectServiceTest`, `ProjectRepositoryIntegrationTest` |

### Code Organization

#### Domain Layer
```java
// Aggregate Root
public class Project extends AggregateRoot<ProjectId> {
    private ProjectId id;
    private TenantId tenantId;
    private ClientId clientId;
    private String name;
    private ProjectStatus status;
    private Money budget;
    private List<ProjectMember> members = new ArrayList<>();
    
    // Factory method
    public static Project create(...) { ... }
    
    // Business methods (mutate state, enforce invariants)
    public void assignMember(UserId userId, ProjectRole role) { ... }
    public void changeStatus(ProjectStatus newStatus) { ... }
    
    // No setters, no anemic getters for collections
    public List<ProjectMember> getMembers() { return Collections.unmodifiableList(members); }
}

// Value Object (Record)
public record Money(BigDecimal amount, Currency currency) {
    public Money {
        requireNonNull(amount);
        requireNonNull(currency);
        if (amount.scale() > 2) throw new IllegalArgumentException("Max 2 decimal places");
    }
    
    public Money add(Money other) { ... }
}

// Repository Interface
public interface ProjectRepository {
    Optional<Project> findById(ProjectId id);
    List<Project> findByTenantId(TenantId tenantId);
    void save(Project project);
    void delete(ProjectId id);
}
```

#### Application Layer
```java
@ApplicationService
@RequiredArgsConstructor
@Transactional
public class ProjectApplicationService {
    private final ProjectRepository projectRepository;
    private final ClientRepository clientRepository;
    private final EventPublisher eventPublisher;
    
    public ProjectDto createProject(CreateProjectCommand command) {
        // Validation
        var client = clientRepository.findById(command.clientId())
            .orElseThrow(() -> new EntityNotFoundException("Client", command.clientId()));
        
        // Domain logic
        var project = Project.create(command, client.getId());
        projectRepository.save(project);
        
        // Event publishing
        eventPublisher.publish(new ProjectCreatedEvent(project.getId(), project.getTenantId()));
        
        return ProjectDto.from(project);
    }
}
```

#### Infrastructure Layer
```java
@Repository
@RequiredArgsConstructor
public class JpaProjectRepository implements ProjectRepository {
    private final ProjectJpaRepository jpaRepository;
    private final ProjectMapper mapper;
    private final TenantContext tenantContext;
    
    @Override
    public Optional<Project> findById(ProjectId id) {
        return jpaRepository.findByIdAndTenantId(id.value(), tenantContext.getTenantId())
            .map(mapper::toDomain);
    }
    
    @Override
    public void save(Project project) {
        jpaRepository.save(mapper.toEntity(project));
    }
}

// Spring Data JPA Repository (package-private)
interface ProjectJpaRepository extends JpaRepository<ProjectEntity, UUID> {
    Optional<ProjectEntity> findByIdAndTenantId(UUID id, UUID tenantId);
    List<ProjectEntity> findByTenantId(UUID tenantId);
}
```

#### Presentation Layer
```java
@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
@Validated
public class ProjectController {
    private final ProjectApplicationService projectService;
    
    @PostMapping
    @PreAuthorize("hasPermission('PROJECT_CREATE')")
    public ResponseEntity<ProjectDto> createProject(@Valid @RequestBody CreateProjectRequest request) {
        var command = CreateProjectCommand.from(request);
        var dto = projectService.createProject(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }
    
    @GetMapping("/{id}")
    @PreAuthorize("hasPermission('PROJECT_READ')")
    public ResponseEntity<ProjectDto> getProject(@PathVariable UUID id) {
        return projectService.findById(ProjectId.of(id))
            .map(ResponseEntity::ok)
            .orElseThrow(() -> new EntityNotFoundException("Project", id));
    }
}
```

### Annotations & Patterns

| Pattern | Usage |
|---------|-------|
| `@RequiredArgsConstructor` | Constructor injection (final fields) |
| `@Transactional` | Application service methods (readOnly = true for queries) |
| `@Validated` + `@Valid` | Controller request validation |
| `@PreAuthorize` | Method-level security |
| `@DomainService` | Domain services (marker) |
| `@ApplicationService` | Application services (marker) |

### Exception Handling
```java
// Domain exceptions (business rule violations)
public class BusinessRuleViolationException extends BusinessException {
    public BusinessRuleViolationException(String message) {
        super(ErrorCode.BUSINESS_RULE_VIOLATION, message);
    }
}

// Not found
public class EntityNotFoundException extends BusinessException {
    public EntityNotFoundException(String entityName, Object id) {
        super(ErrorCode.ENTITY_NOT_FOUND, entityName + " not found: " + id);
    }
}

// Global handler returns RFC 9457 Problem Details
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProblemDetail> handleBusinessException(BusinessException ex, WebRequest request) {
        var problem = ProblemDetail.forStatus(ex.getStatus());
        problem.setTitle(ex.getErrorCode().getTitle());
        problem.setDetail(ex.getMessage());
        problem.setProperty("correlationId", CorrelationIdFilter.getCorrelationId());
        return ResponseEntity.status(ex.getStatus()).body(problem);
    }
}
```

### Testing Patterns
```java
// Unit Test (Domain)
class ProjectTest {
    @Test
    void shouldNotAllowAssigningDuplicateMember() {
        var project = Project.create(...);
        project.assignMember(userId, ProjectRole.CONSULTANT);
        
        assertThatThrownBy(() -> project.assignMember(userId, ProjectRole.PM))
            .isInstanceOf(BusinessRuleViolationException.class)
            .hasMessageContaining("already a member");
    }
}

// Integration Test (Repository)
@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
class JpaProjectRepositoryIntegrationTest {
    @Autowired private JpaProjectRepository repository;
    @Autowired private TestEntityManager em;
    
    @Test
    void shouldFindProjectByTenantId() {
        var tenantId = TenantId.generate();
        var project = ProjectMother.create(tenantId);
        em.persistAndFlush(mapper.toEntity(project));
        
        var found = repository.findByTenantId(tenantId);
        
        assertThat(found).hasSize(1);
    }
}

// Architecture Test (ArchUnit)
@AnalyzeClasses(packages = "com.consultflow")
class ArchitectureTest {
    @ArchTest
    static final ArchRule domainHasNoSpringDependencies = noClasses()
        .that().resideInAPackage("..domain..")
        .should().dependOnClassesThat().haveNameMatching("org.springframework.*");
    
    @ArchTest
    static final ArchRule modulesDoNotAccessOtherModulesInfrastructure = noClasses()
        .that().resideInAPackage("..infrastructure..")
        .should().accessClassesThat().resideInAPackage("..othermodule.infrastructure..");
}
```

### Code Quality Rules

1. **No public fields** - Use accessors or records
2. **No logic in constructors** - Factory methods for complex creation
3. **Immutability by default** - `final` fields, unmodifiable collections
4. **Null safety** - `@NonNull` / `Objects.requireNonNull`, avoid `Optional` in fields
5. **BigDecimal for money** - Never `double`/`float` for financial values
6. **Time API** - `Instant`, `LocalDate`, `OffsetDateTime`, `Duration` (java.time)
7. **Streams over loops** - But not at expense of readability
8. **Fail-fast validation** - At aggregate boundaries, not deep in call stack

---

## TypeScript Standards (Frontend)

### Configuration
- **Strict mode**: `true`
- **No implicit any**: `true`
- **Strict null checks**: `true`
- **Exact optional property types**: `true`
- **No unchecked indexed access**: `true`

### Naming Conventions

| Element | Convention | Example |
|---------|------------|---------|
| Files/Dirs | kebab-case | `project-list.tsx`, `use-project.ts` |
| Components | PascalCase | `ProjectCard`, `ProjectForm` |
| Hooks | camelCase, `use` prefix | `useProjects`, `useProjectMutations` |
| Types/Interfaces | PascalCase | `ProjectDto`, `CreateProjectRequest` |
| Enums | PascalCase, singular | `ProjectStatus`, `TaskPriority` |
| Constants | UPPER_SNAKE_CASE | `MAX_FILE_SIZE_MB` |
| Functions | camelCase | `formatCurrency`, `calculateProgress` |

### Project Structure
```
src/
  features/<module>/
    components/       # Feature-specific components
    hooks/            # Feature-specific hooks (TanStack Query)
    api/              # API client, request/response types
    types.ts          # Shared types for feature
    index.ts          # Public exports
  components/
    ui/               # shadcn/ui primitives (Button, Input, etc.)
    forms/            # Form components
    tables/           # Table components
    charts/           # Chart components
    layouts/          # Layout components
    feedback/         # Toast, Modal, Alert
  hooks/              # Shared hooks (useAuth, useTenant, etc.)
  services/api/       # Base API client, interceptors
  lib/                # Utilities (cn, formatters, validators)
  types/              # Global types (mirror backend DTOs)
  utils/              # Pure utility functions
```

### Component Patterns

#### Server Component Pattern (TanStack Query)
```tsx
// hooks/useProjects.ts
export function useProjects(params?: ProjectListParams) {
  return useQuery({
    queryKey: ['projects', params],
    queryFn: () => apiClient.get<PagedResponse<ProjectDto>>('/projects', { params }),
    select: (response) => response.data,
  });
}

export function useProject(id: string) {
  return useQuery({
    queryKey: ['projects', id],
    queryFn: () => apiClient.get<ProjectDto>(`/projects/${id}`),
    enabled: !!id,
  });
}

// mutations
export function useCreateProject() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: CreateProjectRequest) => 
      apiClient.post<ProjectDto>('/projects', data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['projects'] });
    },
  });
}
```

#### Form Component (React Hook Form + Zod)
```tsx
// components/forms/ProjectForm.tsx
const projectSchema = z.object({
  name: z.string().min(1).max(200),
  clientId: z.string().uuid(),
  startDate: z.date(),
  plannedEndDate: z.date(),
  budget: z.string().regex(/^\d+(\.\d{1,2})?$/),
  currency: z.enum(['EUR', 'USD', 'GBP']),
});

type ProjectFormData = z.infer<typeof projectSchema>;

export function ProjectForm({ defaultValues, onSubmit }: ProjectFormProps) {
  const form = useForm<ProjectFormData>({
    resolver: zodResolver(projectSchema),
    defaultValues,
    mode: 'onBlur',
  });

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-4">
        <FormField
          control={form.control}
          name="name"
          render={({ field }) => (
            <FormItem>
              <FormLabel>Project Name</FormLabel>
              <FormControl>
                <Input placeholder="Enter project name" {...field} />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />
        {/* ... other fields */}
        <Button type="submit">Save</Button>
      </form>
    </Form>
  );
}
```

#### Component Composition
```tsx
// Prefer composition over inheritance
// UI primitives from shadcn/ui
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Card, CardHeader, CardTitle, CardContent } from '@/components/ui/card';

// Feature components compose primitives
export function ProjectCard({ project }: { project: ProjectDto }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>{project.name}</CardTitle>
      </CardHeader>
      <CardContent>
        <ProjectStatusBadge status={project.status} />
        <ProgressValue value={project.progressPercentage} />
      </CardContent>
    </Card>
  );
}
```

### State Management Rules

1. **Server State** → TanStack Query (cache, invalidate, refetch)
2. **Form State** → React Hook Form (local, validated)
3. **UI State** → `useState` / `useReducer` (local to component tree)
4. **Global Client State** → React Context (auth, tenant, theme)
5. **No Redux/Zustand** unless justified by complexity

### API Integration

```tsx
// services/api/client.ts
const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  withCredentials: true, // For HttpOnly refresh cookie
  headers: { 'Content-Type': 'application/json' },
});

// Request interceptor - correlation ID, auth
apiClient.interceptors.request.use((config) => {
  config.headers['X-Correlation-ID'] = crypto.randomUUID();
  return config;
});

// Response interceptor - error handling, token refresh
apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    if (error.response?.status === 401 && !error.config._retry) {
      error.config._retry = true;
      try {
        await refreshAccessToken();
        return apiClient.request(error.config);
      } catch {
        // Redirect to login
      }
    }
    return Promise.reject(error);
  }
);
```

### Type Safety

```tsx
// types/api.ts - Generated from OpenAPI or manual mirror
export interface ProjectDto {
  id: string;
  tenantId: string;
  clientId: string;
  name: string;
  reference: string;
  status: ProjectStatus;
  progressPercentage: number;
  budget: MoneyDto;
  createdAt: string; // ISO 8601
  updatedAt: string;
}

export interface MoneyDto {
  amount: string; // Decimal as string
  currency: Currency;
}

export type ProjectStatus = 
  | 'DRAFT' | 'PLANNING' | 'APPROVED' | 'IN_PROGRESS' 
  | 'ON_HOLD' | 'AT_RISK' | 'COMPLETED' | 'CANCELLED';
```

### Testing Patterns

```tsx
// Unit test (Vitest + RTL)
import { render, screen } from '@testing-library/react';
import { ProjectCard } from './ProjectCard';

describe('ProjectCard', () => {
  it('renders project name and status', () => {
    render(<ProjectCard project={mockProject} />);
    expect(screen.getByText('ERP Implementation')).toBeInTheDocument();
    expect(screen.getByText('IN_PROGRESS')).toBeInTheDocument();
  });
});

// Integration test (Playwright)
test('create project flow', async ({ page }) => {
  await page.goto('/projects/new');
  await page.fill('[name="name"]', 'Test Project');
  await page.selectOption('[name="clientId"]', clientId);
  await page.click('button[type="submit"]');
  await expect(page).toHaveURL(/\/projects\/[a-f0-9-]+/);
});
```

### Code Quality Rules

1. **No `any`** - Use `unknown`, generics, or proper types
2. **No `as Type` casts** - Use type guards, `satisfies`, or Zod parsing
3. **Explicit return types** for exported functions
4. **Destructure props** in component signature
5. **Early returns** for guard clauses
6. **Tailwind classes** - Use `cn()` utility for conditional classes
7. **Accessible HTML** - Semantic elements, ARIA where needed
8. **Responsive** - Mobile-first, test breakpoints

---

## Shared Conventions

### Git
- **Commits**: Conventional Commits (`feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `chore:`)
- **Branches**: `feature/<ticket>-<short-desc>`, `fix/<ticket>-<short-desc>`
- **PRs**: Squash merge, descriptive title, linked issue

### Documentation
- **README.md** per module (backend) / feature (frontend)
- **Architecture Decision Records (ADR)** for significant choices
- **OpenAPI** spec as source of truth for API
- **Mermaid** diagrams in docs (ERD, sequence, component)

### Code Review Checklist
- [ ] Business logic in domain/application, not controllers/components
- [ ] Tenant isolation enforced (backend)
- [ ] Authorization checks present
- [ ] Input validation (both sides)
- [ ] Financial calculations use BigDecimal/string
- [ ] Tests cover happy path + edge cases + authorization
- [ ] No console.log / System.out.println
- [ ] No commented-out code
- [ ] Types are explicit, no `any` / raw types