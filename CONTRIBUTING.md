# Contributing to Salon Management System

Thank you for your interest in contributing to the Salon Management System! This guide will help you understand our development process and how to contribute effectively.

## 📋 Table of Contents

- [Getting Started](#getting-started)
- [Development Workflow](#development-workflow)
- [Issue Guidelines](#issue-guidelines)
- [Coding Standards](#coding-standards)
- [Testing Requirements](#testing-requirements)
- [Pull Request Process](#pull-request-process)

## 🚀 Getting Started

Before contributing, make sure you have:

1. Read the [README.md](./README.md) for project overview and setup instructions
2. Reviewed [ISSUES.md](./ISSUES.md) for current priorities and known issues
3. Set up your development environment following the installation guide
4. Familiarized yourself with the tech stack (Angular 20, Spring Boot 4, PostgreSQL)

## 🔄 Development Workflow

### 1. Pick an Issue

- Browse [ISSUES.md](./ISSUES.md) or GitHub Issues
- Comment on the issue to claim it
- Wait for assignment confirmation before starting work

### 2. Create a Branch

```bash
git checkout -b feature/issue-number-short-description
# or
git checkout -b fix/issue-number-short-description
```

**Branch Naming Convention:**
- `feature/` - New features
- `fix/` - Bug fixes
- `docs/` - Documentation updates
- `refactor/` - Code refactoring
- `test/` - Test additions or updates

### 3. Make Changes

- Keep changes focused and minimal
- Follow existing code style and patterns
- Write clean, self-documenting code
- Add comments only when necessary for complex logic

### 4. Test Your Changes

- Write unit tests for new functionality
- Run existing tests to ensure nothing breaks
- Test manually in the browser/application
- Verify edge cases

### 5. Commit Your Changes

```bash
git add .
git commit -m "Type: Brief description of changes

- Detailed point 1
- Detailed point 2
- Fixes #issue-number"
```

**Commit Message Types:**
- `feat:` - New feature
- `fix:` - Bug fix
- `docs:` - Documentation changes
- `style:` - Code style changes (formatting, no logic change)
- `refactor:` - Code refactoring
- `test:` - Adding or updating tests
- `chore:` - Maintenance tasks

### 6. Push and Create Pull Request

```bash
git push origin your-branch-name
```

Then create a pull request on GitHub with:
- Clear title describing the change
- Reference to related issue(s)
- Description of what was changed and why
- Screenshots for UI changes
- Any migration steps or breaking changes

## 📝 Issue Guidelines

### Creating Issues

When creating new issues, include:

1. **Clear Title:** Concise description of the issue
2. **Description:** Detailed explanation of the problem or feature
3. **Steps to Reproduce:** (for bugs) How to trigger the issue
4. **Expected Behavior:** What should happen
5. **Actual Behavior:** What actually happens
6. **Environment:** OS, browser, versions
7. **Screenshots:** If applicable
8. **Priority Label:** Critical, High, Medium, Low

### Issue Templates

**Bug Report:**
```markdown
## Description
Brief description of the bug

## Steps to Reproduce
1. Go to '...'
2. Click on '...'
3. See error

## Expected Behavior
What should happen

## Actual Behavior
What actually happens

## Environment
- OS: [e.g., Windows 11]
- Browser: [e.g., Chrome 120]
- Java Version: [e.g., 17]
- Node Version: [e.g., 18]

## Screenshots
If applicable, add screenshots
```

**Feature Request:**
```markdown
## Feature Description
Clear description of the proposed feature

## Use Case
Who needs this and why?

## Proposed Solution
How should this be implemented?

## Alternatives Considered
What other approaches were considered?

## Additional Context
Any other relevant information
```

## 💻 Coding Standards

### Backend (Java/Spring Boot)

**General:**
- Use Java 17 features appropriately
- Follow Spring Boot best practices
- Use Lombok to reduce boilerplate
- Keep methods small and focused (< 20 lines ideally)

**Naming Conventions:**
- Classes: `PascalCase` (e.g., `EmployeeService`)
- Methods: `camelCase` (e.g., `getEmployeeById`)
- Constants: `UPPER_SNAKE_CASE` (e.g., `MAX_RETRIES`)
- Packages: `lowercase` (e.g., `demo.demo.service`)

**Code Structure:**
```java
@Service
@RequiredArgsConstructor
public class ExampleService {
    
    private final ExampleRepository repository;
    private static final int MAX_ITEMS = 100;
    
    public ExampleDTO getExample(Long id) {
        return repository.findById(id)
            .map(this::mapToDTO)
            .orElseThrow(() -> new ResourceNotFoundException("Example not found"));
    }
    
    private ExampleDTO mapToDTO(Example entity) {
        // Mapping logic
    }
}
```

**Best Practices:**
- Use DTOs for API responses (don't expose entities directly)
- Validate input using Bean Validation annotations
- Use constructor injection (via `@RequiredArgsConstructor`)
- Handle exceptions appropriately
- Use `Optional` for potentially null values
- Write meaningful log messages

### Frontend (Angular/TypeScript)

**General:**
- Use TypeScript strict mode
- Follow Angular style guide
- Use reactive programming with RxJS
- Implement proper error handling

**Naming Conventions:**
- Components: `kebab-case.component.ts` (e.g., `employee-list.component.ts`)
- Services: `kebab-case.service.ts` (e.g., `employee.service.ts`)
- Interfaces: `PascalCase` (e.g., `Employee`)
- Variables: `camelCase` (e.g., `employeeList`)
- Constants: `UPPER_SNAKE_CASE` (e.g., `API_URL`)

**Component Structure:**
```typescript
@Component({
  selector: 'app-example',
  templateUrl: './example.component.html',
  styleUrls: ['./example.component.css']
})
export class ExampleComponent implements OnInit, OnDestroy {
  
  // Public properties
  items: Item[] = [];
  loading = false;
  
  // Private properties
  private destroy$ = new Subject<void>();
  
  constructor(
    private itemService: ItemService,
    private router: Router
  ) {}
  
  ngOnInit(): void {
    this.loadItems();
  }
  
  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }
  
  loadItems(): void {
    this.loading = true;
    this.itemService.getItems()
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (items) => {
          this.items = items;
          this.loading = false;
        },
        error: (error) => {
          console.error('Error loading items:', error);
          this.loading = false;
        }
      });
  }
}
```

**Best Practices:**
- Unsubscribe from observables in `ngOnDestroy`
- Use async pipe when possible
- Avoid logic in templates
- Use TypeScript interfaces for type safety
- Handle loading and error states
- Use Angular forms (Reactive or Template-driven)
- Keep components focused (Single Responsibility)

### Database

**Naming Conventions:**
- Tables: `snake_case`, plural (e.g., `employees`)
- Columns: `snake_case` (e.g., `first_name`)
- Foreign keys: `table_name_id` (e.g., `employee_id`)
- Indexes: `idx_table_column` (e.g., `idx_employees_email`)

**Best Practices:**
- Always add appropriate indexes
- Use migrations for schema changes
- Add NOT NULL constraints where appropriate
- Use meaningful default values
- Add comments for complex columns
- Ensure data integrity with constraints

## 🧪 Testing Requirements

### Backend Tests

**Unit Tests:**
```java
@ExtendWith(MockitoExtension.class)
class ExampleServiceTest {
    
    @Mock
    private ExampleRepository repository;
    
    @InjectMocks
    private ExampleService service;
    
    @Test
    void shouldGetExampleById() {
        // Given
        Example example = new Example();
        when(repository.findById(1L)).thenReturn(Optional.of(example));
        
        // When
        ExampleDTO result = service.getExample(1L);
        
        // Then
        assertNotNull(result);
        verify(repository).findById(1L);
    }
}
```

**Integration Tests:**
```java
@SpringBootTest
@AutoConfigureMockMvc
class ExampleControllerIT {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Test
    void shouldGetExample() throws Exception {
        mockMvc.perform(get("/api/examples/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1));
    }
}
```

### Frontend Tests

**Component Tests:**
```typescript
describe('ExampleComponent', () => {
  let component: ExampleComponent;
  let fixture: ComponentFixture<ExampleComponent>;
  let service: jasmine.SpyObj<ExampleService>;

  beforeEach(async () => {
    const serviceSpy = jasmine.createSpyObj('ExampleService', ['getItems']);
    
    await TestBed.configureTestingModule({
      declarations: [ ExampleComponent ],
      providers: [
        { provide: ExampleService, useValue: serviceSpy }
      ]
    }).compileComponents();
    
    service = TestBed.inject(ExampleService) as jasmine.SpyObj<ExampleService>;
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
  
  it('should load items on init', () => {
    service.getItems.and.returnValue(of([{id: 1, name: 'Test'}]));
    component.ngOnInit();
    expect(component.items.length).toBe(1);
  });
});
```

### Test Coverage Goals

- **Minimum:** 70% code coverage
- **Target:** 80% code coverage
- **Critical paths:** 100% coverage (authentication, payments, data modification)

## 🔍 Pull Request Process

### Before Submitting

- [ ] All tests pass (`mvn test` and `npm test`)
- [ ] Code follows style guidelines
- [ ] New code has appropriate tests
- [ ] Documentation updated if needed
- [ ] No merge conflicts with main branch
- [ ] Commits are clean and well-organized

### PR Checklist

```markdown
## Description
Brief description of changes

## Related Issue
Fixes #issue-number

## Type of Change
- [ ] Bug fix (non-breaking change fixing an issue)
- [ ] New feature (non-breaking change adding functionality)
- [ ] Breaking change (fix or feature causing existing functionality to change)
- [ ] Documentation update

## Testing
- [ ] Unit tests added/updated
- [ ] Integration tests added/updated
- [ ] Manual testing completed
- [ ] All tests pass

## Screenshots (if applicable)
Add screenshots for UI changes

## Checklist
- [ ] Code follows project style guidelines
- [ ] Self-review completed
- [ ] Comments added for complex code
- [ ] Documentation updated
- [ ] No new warnings generated
- [ ] Tests added proving fix/feature works
- [ ] Dependent changes merged and published
```

### Review Process

1. **Automated Checks:** CI/CD pipeline runs tests and linting
2. **Code Review:** At least one team member reviews the code
3. **Changes Requested:** Address feedback and update PR
4. **Approval:** PR is approved by reviewer
5. **Merge:** Maintainer merges the PR

### After Merge

- Delete the feature branch
- Update related issues status
- Notify stakeholders if needed
- Monitor for any issues in production

## 🐛 Debugging Tips

### Backend Debugging

```bash
# Run with debug logging
mvn spring-boot:run -Dspring-boot.run.arguments=--logging.level.demo.demo=DEBUG

# Remote debugging
mvn spring-boot:run -Dagentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=5005
```

### Frontend Debugging

```bash
# Enable source maps
ng serve --source-map

# Use Angular DevTools (Chrome extension)
# Open browser console and use: ng.probe($0)
```

### Database Debugging

```sql
-- Enable query logging in application.properties
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

## 📚 Resources

- [Angular Documentation](https://angular.io/docs)
- [Spring Boot Reference](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [PostgreSQL Documentation](https://www.postgresql.org/docs/)
- [TypeScript Handbook](https://www.typescriptlang.org/docs/)
- [RxJS Documentation](https://rxjs.dev/)

## ❓ Questions?

If you have questions about contributing:

1. Check existing documentation (README, ISSUES, this file)
2. Search closed issues for similar questions
3. Ask in the issue you're working on
4. Contact project maintainers

## 📄 License

By contributing, you agree that your contributions will be licensed under the same license as the project (see [LICENCE.md.txt](./LICENCE.md.txt)).

---

**Thank you for contributing to make the Salon Management System better!** 🎉
