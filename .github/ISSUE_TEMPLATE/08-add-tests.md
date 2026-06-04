---
name: Add Tests and Improve Test Coverage
about: Implement comprehensive testing infrastructure
title: '[TESTING] Add Comprehensive Test Suite'
labels: testing, medium-priority, backend, frontend
assignees: ''
---

## 🧪 Testing Improvements Needed

The application currently lacks comprehensive test coverage. This issue tracks the implementation of a complete testing infrastructure for both frontend and backend.

## 🔍 Current State

**Frontend:**
- Angular testing infrastructure exists (Karma/Jasmine)
- Component spec files are generated but likely empty/minimal
- No evidence of comprehensive test coverage

**Backend:**
- Spring Boot Test dependency is included
- No test files found in repository
- No test coverage reports

## ✅ Testing Goals

### Code Coverage Targets
- **Unit Tests:** 80% code coverage minimum
- **Integration Tests:** Cover all critical paths
- **E2E Tests:** Cover main user workflows

## 📋 Frontend Testing Requirements

### Unit Tests - Components
- [ ] **Client Management**
  - Client list component
  - Client form component (create/edit)
  - Client detail component

- [ ] **Employee Management**
  - Employee list component
  - Employee form component
  - Employee detail component

- [ ] **Reservation Management**
  - Reservation list component
  - Reservation form component
  - Reservation calendar component

- [ ] **Shift Management**
  - Shift calendar component
  - Shift settings component
  - Shift swap component

- [ ] **Reports**
  - KPI dashboard component
  - Revenue reports component
  - Employee performance component

### Unit Tests - Services
- [ ] Test all HTTP service methods
- [ ] Test error handling
- [ ] Test data transformation
- [ ] Test RxJS operators
- [ ] Mock HTTP calls with HttpClientTestingModule

Example:
```typescript
describe('ReservationService', () => {
  let service: ReservationService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [ReservationService]
    });
    service = TestBed.inject(ReservationService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  it('should fetch reservations', () => {
    const mockData = [/* mock reservations */];
    
    service.getAllReservations().subscribe(data => {
      expect(data).toEqual(mockData);
    });

    const req = httpMock.expectOne('http://localhost:8080/api/reservations');
    expect(req.request.method).toBe('GET');
    req.flush(mockData);
  });
});
```

### Integration Tests
- [ ] Test component-service integration
- [ ] Test routing
- [ ] Test form validation
- [ ] Test authentication flows

### E2E Tests (Protractor/Cypress)
- [ ] User can book an appointment
- [ ] User can manage clients
- [ ] User can manage employees
- [ ] User can view reports
- [ ] User can configure settings

## 📋 Backend Testing Requirements

### Unit Tests - Services

Create test classes for all service layers:

- [ ] **ClientService**
  - Test CRUD operations
  - Test search functionality
  - Test validation

- [ ] **EmployeeService**
  - Test employee management
  - Test shift assignment
  - Test vacation management

- [ ] **ReservationService**
  - Test booking logic
  - Test conflict detection
  - Test status updates

- [ ] **ShiftOverrideService**
  - Test effective shift calculation
  - Test override priority
  - Test vacation validation

- [ ] **SmsService**
  - Test phone number normalization
  - Test message building
  - Test error handling
  - Mock HTTP calls

Example:
```java
@SpringBootTest
class ReservationServiceTest {
    
    @MockBean
    private ReservationRepository repository;
    
    @Autowired
    private ReservationService service;
    
    @Test
    void testCreateReservation() {
        // Given
        ReservationDTO dto = new ReservationDTO();
        dto.setClientId(1L);
        dto.setEmployeeId(1L);
        
        // When
        Reservation result = service.create(dto);
        
        // Then
        assertNotNull(result);
        verify(repository).save(any(Reservation.class));
    }
    
    @Test
    void testConflictDetection() {
        // Test double-booking prevention
    }
}
```

### Unit Tests - Controllers

- [ ] Test all REST endpoints
- [ ] Test request validation
- [ ] Test error responses
- [ ] Test status codes
- [ ] Use MockMvc for controller testing

Example:
```java
@WebMvcTest(ReservationController.class)
class ReservationControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private ReservationService service;
    
    @Test
    void testGetAllReservations() throws Exception {
        mockMvc.perform(get("/api/reservations"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }
    
    @Test
    void testCreateReservation() throws Exception {
        String json = "{ \"clientId\": 1, \"employeeId\": 1 }";
        
        mockMvc.perform(post("/api/reservations")
            .contentType(MediaType.APPLICATION_JSON)
            .content(json))
            .andExpect(status().isCreated());
    }
}
```

### Integration Tests

- [ ] Test database operations (use H2 for testing)
- [ ] Test JPA repositories
- [ ] Test transaction management
- [ ] Test data consistency

Example:
```java
@SpringBootTest
@AutoConfigureTestDatabase
class ReservationRepositoryTest {
    
    @Autowired
    private ReservationRepository repository;
    
    @Test
    void testFindForSmsReminder() {
        // Given
        LocalDateTime tomorrow = LocalDateTime.now().plusDays(1);
        Reservation reservation = createTestReservation(tomorrow);
        repository.save(reservation);
        
        // When
        List<Reservation> results = repository.findForSmsReminder(
            tomorrow.minusHours(1), 
            tomorrow.plusHours(1)
        );
        
        // Then
        assertFalse(results.isEmpty());
    }
}
```

### Scheduler Tests

- [ ] Test SmsReminderScheduler
- [ ] Test scheduled job execution
- [ ] Test with different time scenarios

## 🛠️ Testing Infrastructure Setup

### Frontend

1. **Configure Karma**
```javascript
// karma.conf.js
module.exports = function(config) {
  config.set({
    frameworks: ['jasmine', '@angular-devkit/build-angular'],
    plugins: [
      require('karma-jasmine'),
      require('karma-chrome-headless-launcher'),
      require('karma-coverage')
    ],
    coverageReporter: {
      type: 'html',
      dir: require('path').join(__dirname, './coverage')
    }
  });
};
```

2. **Add test scripts to package.json**
```json
{
  "scripts": {
    "test": "ng test",
    "test:coverage": "ng test --code-coverage",
    "test:ci": "ng test --watch=false --browsers=ChromeHeadless"
  }
}
```

### Backend

1. **Add test dependencies to pom.xml**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>test</scope>
</dependency>
```

2. **Configure test properties**
Create `src/test/resources/application-test.properties`:
```properties
spring.datasource.url=jdbc:h2:mem:testdb
spring.datasource.username=sa
spring.datasource.password=

spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=false

sms.enabled=false
```

3. **Add JaCoCo for coverage**
```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.11</version>
    <executions>
        <execution>
            <goals>
                <goal>prepare-agent</goal>
                <goal>report</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

## 📊 Test Coverage Reporting

### Frontend
- [ ] Configure Istanbul/NYC for coverage
- [ ] Generate HTML coverage reports
- [ ] Set minimum coverage thresholds
- [ ] Add coverage badge to README

### Backend
- [ ] Configure JaCoCo for coverage
- [ ] Generate HTML and XML reports
- [ ] Set minimum coverage thresholds (80%)
- [ ] Fail build if coverage drops below threshold

## 🔄 Continuous Integration

- [ ] Add test execution to CI/CD pipeline
- [ ] Run tests on every pull request
- [ ] Block merge if tests fail
- [ ] Publish coverage reports
- [ ] Set up automated testing for different browsers (frontend)

## 🧪 Test Categories

### Priority 1 - Critical Tests
Focus on business-critical functionality:
- [ ] Reservation booking
- [ ] Shift assignment
- [ ] SMS reminder sending
- [ ] Client/employee CRUD

### Priority 2 - Important Tests
- [ ] Reports generation
- [ ] Checkout process
- [ ] Settings management
- [ ] Shift swapping

### Priority 3 - Nice to Have
- [ ] Edge cases
- [ ] Performance tests
- [ ] Load tests
- [ ] Security tests

## 📎 Files to Create

### Frontend Tests
Create `*.spec.ts` files for:
- All components (20+ files)
- All services (10+ files)
- Key directives/pipes
- E2E test suites

### Backend Tests
Create test classes for:
- All services (8+ classes)
- All controllers (8+ classes)
- All repositories (8+ classes)
- Scheduler tests
- Integration tests

## 🏷️ Priority

**Medium** - Important for code quality and maintainability, but doesn't block initial deployment

## 💡 Best Practices

1. **Follow AAA Pattern**
   - Arrange: Set up test data
   - Act: Execute the code under test
   - Assert: Verify the results

2. **Test Naming Convention**
   ```
   should_ExpectedBehavior_When_StateUnderTest
   ```

3. **Keep Tests Isolated**
   - Each test should be independent
   - Clean up after each test
   - Don't rely on test execution order

4. **Use Test Data Builders**
   - Create helper methods for test data
   - Make tests readable and maintainable

5. **Mock External Dependencies**
   - Don't call real APIs in tests
   - Use mocks for databases, HTTP, etc.
   - Test in isolation

## 📚 Resources

- [Angular Testing Guide](https://angular.io/guide/testing)
- [Spring Boot Testing](https://spring.io/guides/gs/testing-web/)
- [JUnit 5 User Guide](https://junit.org/junit5/docs/current/user-guide/)
- [Jasmine Documentation](https://jasmine.github.io/)
