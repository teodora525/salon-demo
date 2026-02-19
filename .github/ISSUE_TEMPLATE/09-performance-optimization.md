---
name: Performance Optimization
about: Optimize application performance for production
title: '[PERFORMANCE] Optimize Application Performance'
labels: enhancement, performance, backend, frontend
assignees: ''
---

## 🚀 Performance Optimization Goals

Optimize the Salon Management System for better performance, scalability, and user experience.

## 🔍 Current Performance Concerns

### Backend Issues
1. **N+1 Query Problem** - Potential in reservation/employee lookups
2. **No Caching** - Repeated database queries for static data
3. **No Pagination** - All endpoints return full datasets
4. **SQL Logging Enabled in Production** - `spring.jpa.show-sql=true`
5. **No Connection Pooling Configuration** - Using defaults
6. **No Database Indexing Strategy** - May cause slow queries

### Frontend Issues
1. **No Lazy Loading** - All modules loaded at startup
2. **No Virtual Scrolling** - May struggle with large lists
3. **No Request Caching** - Repeated API calls for same data
4. **Bundle Size** - Not optimized for production
5. **Change Detection** - Default strategy (not OnPush)

## ✅ Backend Optimizations

### Database Optimizations

#### Add Pagination
- [ ] Implement pagination for all list endpoints
- [ ] Use Spring Data Pageable
- [ ] Return Page<T> instead of List<T>
- [ ] Add page size limits

Example:
```java
@GetMapping("/reservations")
public Page<Reservation> getAll(
    @PageableDefault(size = 20, sort = "dateTime", direction = Sort.Direction.DESC) 
    Pageable pageable
) {
    return reservationService.findAll(pageable);
}
```

#### Add Database Indexes
- [ ] Index foreign keys (employee_id, client_id, service_id)
- [ ] Index frequently queried fields (dateTime, status)
- [ ] Composite index for shift queries (employee_id, date)
- [ ] Index for SMS reminder query

Example:
```java
@Entity
@Table(indexes = {
    @Index(name = "idx_reservation_datetime", columnList = "dateTime"),
    @Index(name = "idx_reservation_employee", columnList = "employee_id"),
    @Index(name = "idx_reservation_status", columnList = "status")
})
public class Reservation {
    // ...
}
```

#### Optimize JPA Queries
- [ ] Use @EntityGraph to prevent N+1 queries
- [ ] Use fetch joins for associations
- [ ] Use DTO projections for list views
- [ ] Avoid EAGER fetching

Example:
```java
@EntityGraph(attributePaths = {"employee", "client", "service"})
@Query("SELECT r FROM Reservation r WHERE r.status = :status")
List<Reservation> findByStatus(@Param("status") ReservationStatus status);
```

#### Add Caching
- [ ] Enable Spring Cache
- [ ] Cache services, products, settings
- [ ] Cache shift templates
- [ ] Configure cache eviction strategies

Example:
```java
@Configuration
@EnableCaching
public class CacheConfig {
    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager(
            "services", "products", "settings", "shiftTemplates"
        );
    }
}

@Service
public class ServiceService {
    @Cacheable("services")
    public List<Service> getAllServices() {
        return repository.findAll();
    }
    
    @CacheEvict(value = "services", allEntries = true)
    public Service createService(Service service) {
        return repository.save(service);
    }
}
```

### Connection Pool Configuration
- [ ] Configure HikariCP properly
- [ ] Set appropriate pool size
- [ ] Configure connection timeout
- [ ] Add connection validation

Example (application.properties):
```properties
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=30000
spring.datasource.hikari.idle-timeout=600000
spring.datasource.hikari.max-lifetime=1800000
```

### Async Processing
- [ ] Use @Async for SMS sending
- [ ] Use @Async for email sending
- [ ] Use @Async for report generation
- [ ] Configure thread pool

Example:
```java
@Configuration
@EnableAsync
public class AsyncConfig {
    @Bean
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.initialize();
        return executor;
    }
}

@Service
public class SmsService {
    @Async
    public CompletableFuture<Void> sendSms(String phone, String message) {
        // Send SMS
        return CompletableFuture.completedFuture(null);
    }
}
```

### Disable Production Debug Features
- [ ] Set `spring.jpa.show-sql=false` for production
- [ ] Disable `spring.jpa.properties.hibernate.format_sql`
- [ ] Configure proper logging levels
- [ ] Remove debug endpoints

## ✅ Frontend Optimizations

### Lazy Loading
- [ ] Implement lazy loading for route modules
- [ ] Split bundle by routes
- [ ] Load modules on demand

Example:
```typescript
const routes: Routes = [
  {
    path: 'clients',
    loadChildren: () => import('./pages/clients/clients.module')
      .then(m => m.ClientsModule)
  },
  {
    path: 'employees',
    loadChildren: () => import('./pages/employees/employees.module')
      .then(m => m.EmployeesModule)
  }
];
```

### Change Detection Optimization
- [ ] Use OnPush change detection strategy
- [ ] Use trackBy in ngFor
- [ ] Unsubscribe from observables properly
- [ ] Use async pipe instead of manual subscriptions

Example:
```typescript
@Component({
  selector: 'app-client-list',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ClientListComponent {
  trackByClientId(index: number, client: Client): number {
    return client.id;
  }
}
```

### Virtual Scrolling
- [ ] Implement virtual scrolling for long lists
- [ ] Use Angular CDK virtual scroll
- [ ] Set appropriate buffer sizes

Example:
```html
<cdk-virtual-scroll-viewport itemSize="50" class="list-viewport">
  <div *cdkVirtualFor="let client of clients; trackBy: trackByClientId">
    {{ client.name }}
  </div>
</cdk-virtual-scroll-viewport>
```

### HTTP Caching
- [ ] Implement HTTP caching for GET requests
- [ ] Use RxJS shareReplay for common requests
- [ ] Add cache invalidation strategy

Example:
```typescript
@Injectable()
export class ServiceService {
  private servicesCache$ = this.http.get<Service[]>('/api/services')
    .pipe(
      shareReplay({ bufferSize: 1, refCount: true })
    );

  getAllServices(): Observable<Service[]> {
    return this.servicesCache$;
  }
}
```

### Build Optimization
- [ ] Enable production build optimizations
- [ ] Enable AOT compilation
- [ ] Enable tree shaking
- [ ] Configure budgets
- [ ] Analyze bundle size

Example (angular.json):
```json
{
  "configurations": {
    "production": {
      "optimization": true,
      "outputHashing": "all",
      "sourceMap": false,
      "namedChunks": false,
      "aot": true,
      "extractLicenses": true,
      "buildOptimizer": true,
      "budgets": [
        {
          "type": "initial",
          "maximumWarning": "500kb",
          "maximumError": "1mb"
        }
      ]
    }
  }
}
```

### Image Optimization
- [ ] Use WebP format where supported
- [ ] Implement lazy loading for images
- [ ] Use appropriate image sizes
- [ ] Add CDN for static assets

### Service Worker / PWA
- [ ] Add service worker for offline support
- [ ] Cache API responses
- [ ] Cache static assets
- [ ] Add update notification

## 📊 Performance Monitoring

### Add Performance Metrics
- [ ] Add Spring Boot Actuator
- [ ] Add Micrometer metrics
- [ ] Monitor database query times
- [ ] Monitor HTTP response times
- [ ] Track memory usage

Example:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

### Frontend Performance Monitoring
- [ ] Add Angular performance budgets
- [ ] Monitor bundle sizes
- [ ] Track initial load time
- [ ] Monitor runtime performance
- [ ] Add error tracking (e.g., Sentry)

## 🧪 Performance Testing

### Load Testing
- [ ] Test with 100 concurrent users
- [ ] Test with 1000 reservations
- [ ] Test with 100 employees
- [ ] Identify bottlenecks
- [ ] Test database connection pool

Tools:
- Apache JMeter for backend load testing
- Lighthouse for frontend performance
- WebPageTest for network analysis

### Benchmarking
- [ ] Measure endpoint response times
- [ ] Measure database query times
- [ ] Measure frontend rendering times
- [ ] Set performance baselines
- [ ] Monitor performance regression

## 🎯 Performance Targets

### Backend
- API response time: < 200ms (p95)
- Database query time: < 50ms (p95)
- Concurrent users: 100+
- Throughput: 1000 req/sec

### Frontend
- First Contentful Paint: < 1.5s
- Time to Interactive: < 3.5s
- Bundle size: < 1MB
- Lighthouse score: > 90

## 📎 Priority Optimizations

### High Priority (Must Do)
1. Add pagination to all list endpoints
2. Disable SQL logging in production
3. Implement lazy loading for Angular modules
4. Add database indexes
5. Use OnPush change detection

### Medium Priority (Should Do)
1. Implement caching for static data
2. Add virtual scrolling for long lists
3. Optimize bundle size
4. Add @EntityGraph for N+1 prevention
5. Configure connection pooling

### Low Priority (Nice to Have)
1. Add service worker
2. Implement advanced caching strategies
3. Add CDN for assets
4. Implement async processing
5. Add performance monitoring

## 🏷️ Priority

**Medium** - Improves user experience and scalability but not critical for initial deployment

## 💡 Additional Recommendations

1. **Use HTTP/2**
   - Enables multiplexing
   - Reduces latency

2. **Enable GZIP Compression**
   - Reduce transfer size
   - Configure in Spring Boot

3. **Database Query Optimization**
   - Use EXPLAIN ANALYZE
   - Optimize slow queries
   - Consider read replicas

4. **Frontend Code Splitting**
   - Split by routes
   - Split by features
   - Reduce initial bundle

5. **Consider Redis**
   - For distributed caching
   - For session management
   - For real-time features
