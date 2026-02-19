---
name: Fix DNS/Configuration Issues
about: Fix hardcoded URLs and improve environment configuration
title: '[BUG] Fix Hardcoded URLs and Environment Configuration'
labels: bug, high-priority, configuration, backend, frontend
assignees: ''
---

## 🐛 Problem Description

The application has multiple hardcoded URLs and configurations that make it unsuitable for production deployment. All URLs are hardcoded to `localhost` which will cause DNS/connection errors in production environments.

## 🔍 Issues Identified

### 1. **Frontend - Hardcoded API URLs** 🚨 Critical
**Location:** All frontend services  
**Issue:** API base URL hardcoded to `http://localhost:8080/api/`

**Affected Files (10 services):**
- `/frontend/salon-app/src/app/services/service.service.ts`
- `/frontend/salon-app/src/app/services/client.service.ts`
- `/frontend/salon-app/src/app/services/product.service.ts`
- `/frontend/salon-app/src/app/services/employee.service.ts`
- `/frontend/salon-app/src/app/services/reservation.service.ts`
- `/frontend/salon-app/src/app/services/shifts.service.ts`
- `/frontend/salon-app/src/app/services/reports.service.ts`
- `/frontend/salon-app/src/app/services/checkout.service.ts`
- `/frontend/salon-app/src/app/services/salon-hours.service.ts`
- `/frontend/salon-app/src/app/services/shift-overrides.service.ts`

**Impact:** Application won't work in production or any non-localhost environment

### 2. **Backend - Duplicate CORS Configuration** ⚠️ High
**Location:** Multiple files  
**Issue:** CORS configured in both `CorsConfig.java` and individual `@CrossOrigin` annotations

**Files:**
- `/backend/demo/src/main/java/demo/demo/config/CorsConfig.java` - Global config for `/api/**`
- 10 controller classes with `@CrossOrigin(origins = "http://localhost:4200")` annotations

**Impact:** Redundant configuration, potential for inconsistency, production CORS errors

### 3. **Backend - Hardcoded Database Credentials** 🚨 Critical
**Location:** `/backend/demo/src/main/resources/application.properties`  
**Issue:** Database credentials exposed in plain text

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/salon-app
spring.datasource.username=postgres
spring.datasource.password=123456
```

**Impact:** Security vulnerability, cannot deploy to different environments

### 4. **Backend - Hardcoded SMS Gateway** 🚨 Critical
**Location:** `/backend/demo/src/main/resources/application.properties`  
**Issue:** SMS gateway configured with private IP address

```properties
sms.gateway.baseUrl=http://192.168.0.50:8080
sms.gateway.token=studioIvanaKikaSmsSender
```

**Impact:** Won't work in production, DNS resolution will fail for private IPs

## ✅ Required Fixes

### Phase 1 - Critical (Must Fix Before Production)

#### Frontend Environment Configuration
- [ ] Create environment configuration files
  - `src/environments/environment.ts` (development)
  - `src/environments/environment.prod.ts` (production)
- [ ] Add API base URL to environment config
- [ ] Update all 10 services to use environment-based URLs
- [ ] Add build configuration for different environments

**Example:**
```typescript
// environment.ts
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080/api'
};

// service.service.ts
import { environment } from '../../environments/environment';

export class ServiceService {
  private apiUrl = `${environment.apiUrl}/services`;
}
```

#### Backend CORS Cleanup
- [ ] Remove all `@CrossOrigin` annotations from controllers
- [ ] Update `CorsConfig.java` to use environment variable for allowed origins
- [ ] Add documentation for CORS configuration

#### Backend Environment Variables
- [ ] Remove sensitive data from `application.properties`
- [ ] Use environment variables for:
  - Database URL, username, password
  - SMS gateway URL and token
  - CORS allowed origins
  - Server port (if needed)
- [ ] Create `application-dev.properties` and `application-prod.properties`
- [ ] Update README with environment setup instructions

**Example:**
```properties
# application.properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/salon-app}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD}

sms.gateway.baseUrl=${SMS_GATEWAY_URL}
sms.gateway.token=${SMS_GATEWAY_TOKEN}

cors.allowed.origins=${CORS_ORIGINS:http://localhost:4200}
```

### Phase 2 - Production Readiness

- [ ] Create Docker configuration with environment variables
- [ ] Create `.env.example` file with all required variables
- [ ] Add validation for required environment variables on startup
- [ ] Create deployment guide documentation
- [ ] Set up CI/CD with environment-specific builds

### Phase 3 - Additional Improvements

- [ ] Add health check endpoint
- [ ] Add environment indicator in UI (dev/staging/prod)
- [ ] Implement secrets management (e.g., AWS Secrets Manager, HashiCorp Vault)
- [ ] Add logging for configuration loading
- [ ] Create configuration validation tests

## 🔧 Implementation Checklist

### Frontend Changes
```bash
# 1. Create environment files
ng generate environments

# 2. Update angular.json build configurations
# 3. Update all services to use environment.apiUrl
# 4. Test build for different environments
ng build --configuration production
```

### Backend Changes
```bash
# 1. Create application-{env}.properties files
# 2. Update main application.properties
# 3. Test with environment variables
export DB_PASSWORD=yourpassword
./mvnw spring-boot:run

# 4. Document all required environment variables
```

## 📎 Files to Modify

### Frontend (12 files)
- Create: `src/environments/environment.ts`
- Create: `src/environments/environment.prod.ts`
- Update: All 10 service files (*.service.ts)
- Update: `angular.json` (build configurations)

### Backend (12+ files)
- Update: `application.properties`
- Create: `application-dev.properties`
- Create: `application-prod.properties`
- Update: `CorsConfig.java`
- Remove: `@CrossOrigin` from 10 controllers
- Create: `.env.example`
- Update: `README.md`

## 📋 Environment Variables Documentation

Create a comprehensive list of all required environment variables:

```bash
# Database
DB_URL=jdbc:postgresql://localhost:5432/salon-app
DB_USERNAME=postgres
DB_PASSWORD=your_secure_password

# SMS Gateway
SMS_GATEWAY_URL=https://sms-gateway.example.com
SMS_GATEWAY_TOKEN=your_token_here
SMS_ENABLED=true

# CORS
CORS_ORIGINS=http://localhost:4200,https://salon.example.com

# Application
SPRING_PROFILES_ACTIVE=dev
SERVER_PORT=8080
```

## 🧪 Testing Requirements

- [ ] Test frontend with different environment configurations
- [ ] Test backend with environment variables
- [ ] Test CORS from different origins
- [ ] Test database connection with env vars
- [ ] Test SMS gateway with production URL
- [ ] Verify no secrets in committed code
- [ ] Test Docker deployment with .env file

## 🔒 Security Checklist

- [ ] Remove all hardcoded passwords from version control
- [ ] Add `.env` to `.gitignore`
- [ ] Rotate all exposed credentials
- [ ] Use strong passwords for production database
- [ ] Use HTTPS in production
- [ ] Implement proper secret rotation strategy

## 🏷️ Priority

**Critical** - Application cannot be deployed to production without these fixes

## 💡 Additional Recommendations

1. **Use Configuration Management**
   - Consider Spring Cloud Config for centralized configuration
   - Use Kubernetes ConfigMaps/Secrets if deploying to K8s

2. **Add Configuration Validation**
   - Fail fast on startup if required environment variables are missing
   - Log configuration loading (without exposing secrets)

3. **Document Deployment Process**
   - Create deployment guide for different environments
   - Add troubleshooting section for common configuration issues

4. **Consider Using Proxy**
   - For development, consider using Angular proxy to avoid CORS issues
   - Update `proxy.conf.json` for local development

5. **Infrastructure as Code**
   - Consider Terraform or similar for infrastructure setup
   - Document all infrastructure requirements
