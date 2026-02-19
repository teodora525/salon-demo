<div align="center">

# 💇‍♀️ Salon Management System

### Modern Full-Stack Application for Hair Salon Operations

[![Angular](https://img.shields.io/badge/Angular-20-DD0031?style=for-the-badge&logo=angular&logoColor=white)](https://angular.io/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.0-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-17-007396?style=for-the-badge&logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-316192?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![License](https://img.shields.io/badge/License-Proprietary-red?style=for-the-badge)](./LICENCE.md.txt)

[Features](#-features) • [Tech Stack](#-tech-stack) • [Getting Started](#-getting-started) • [Architecture](#-architecture) • [Issues & Contributing](./ISSUES.md)

</div>

---

## 📖 About

**Salon Management System** is a comprehensive web application designed to streamline and modernize hair salon operations. This enterprise-grade solution provides tools for managing appointments, clients, employees, services, products, and business analytics — all in one unified platform.

Built with cutting-edge technologies, this system offers an intuitive user interface paired with a robust backend, ensuring reliability, scalability, and an exceptional user experience for salon owners and staff.

## ✨ Features

### 📅 **Reservation Management**
- **Online Booking System**: Clients can book appointments with real-time availability
- **Appointment Scheduling**: Manage multiple appointments with conflict detection
- **Calendar View**: Visual representation of daily, weekly, and monthly schedules
- **SMS Reminders**: Automated notifications to reduce no-shows

### 👥 **Client Management**
- **Client Profiles**: Comprehensive client information and history
- **Client History**: Track previous appointments, services, and preferences
- **Client Database**: Search and filter capabilities for easy access

### 👨‍💼 **Employee Management**
- **Staff Profiles**: Employee information, specializations, and schedules
- **Shift Assignment**: Manage employee working hours and schedules
- **Shift Swapping**: Employee shift swap requests and approvals
- **Performance Tracking**: Monitor employee productivity and service metrics

### 💼 **Service & Product Management**
- **Service Catalog**: Comprehensive list of salon services with pricing
- **Product Inventory**: Track salon products and retail items
- **Checkout System**: Point-of-sale functionality for services and products

### 📊 **Business Intelligence & Reports**
- **KPI Dashboard**: Key performance indicators at a glance
- **Revenue Analytics**: Daily and monthly revenue tracking
- **Employee Performance**: Individual employee statistics and metrics
- **Visual Reports**: Charts and graphs powered by Chart.js
- **PDF Export**: Generate and download reports with jsPDF

### ⚙️ **Settings & Configuration**
- **Salon Hours**: Configure operating hours and special schedules
- **Working Hours**: Set employee availability and breaks
- **Salon Settings**: Customize system preferences and branding

## 🛠️ Tech Stack

### Frontend
| Technology | Version | Purpose |
|-----------|---------|---------|
| **Angular** | 20.0.0 | Modern SPA framework |
| **TypeScript** | 5.8.2 | Type-safe development |
| **Chart.js** | 4.5.1 | Data visualization |
| **ng2-charts** | 8.0.0 | Angular Chart.js integration |
| **jsPDF** | 4.0.0 | PDF report generation |
| **RxJS** | 7.8.0 | Reactive programming |

### Backend
| Technology | Version | Purpose |
|-----------|---------|---------|
| **Spring Boot** | 4.0.0 | Enterprise Java framework |
| **Java** | 17 | Programming language |
| **Spring Data JPA** | Latest | Database ORM |
| **PostgreSQL** | Latest | Relational database |
| **Lombok** | Latest | Boilerplate code reduction |

## 🏗️ Architecture

```
salon-demo/
├── frontend/               # Angular Application
│   └── salon-app/
│       ├── src/
│       │   ├── app/
│       │   │   ├── pages/          # Feature modules
│       │   │   │   ├── clients/    # Client management
│       │   │   │   ├── employees/  # Employee management
│       │   │   │   ├── products/   # Product inventory
│       │   │   │   ├── reports/    # Analytics & reporting
│       │   │   │   ├── reservations/ # Booking system
│       │   │   │   ├── services/   # Service catalog
│       │   │   │   └── settings/   # Configuration
│       │   │   ├── models/         # TypeScript interfaces
│       │   │   ├── services/       # API services
│       │   │   └── layout/         # UI components
│       │   └── styles.css
│       ├── package.json
│       └── angular.json
│
└── backend/                # Spring Boot Application
    └── demo/
        ├── src/
        │   └── main/
        │       └── java/demo/demo/
        │           ├── controller/    # REST API endpoints
        │           ├── service/       # Business logic
        │           ├── repository/    # Data access layer
        │           ├── entity/        # Database models
        │           └── dto/          # Data transfer objects
        └── pom.xml
```

## 🚀 Getting Started

### Prerequisites

Before you begin, ensure you have the following installed:

- **Node.js** (v18 or higher) and npm
- **Java Development Kit (JDK)** 17 or higher
- **PostgreSQL** database server
- **Maven** (usually bundled with IDEs)
- **Git**

### 🔧 Installation

#### 1️⃣ Clone the Repository

```bash
git clone https://github.com/teodora525/salon-demo.git
cd salon-demo
```

#### 2️⃣ Backend Setup

```bash
# Navigate to backend directory
cd backend/demo

# Configure database connection
# Edit src/main/resources/application.properties with your PostgreSQL credentials:
# spring.datasource.url=jdbc:postgresql://localhost:5432/salon_db
# spring.datasource.username=your_username
# spring.datasource.password=your_password

# Build the application
mvn clean install

# Run the Spring Boot application
mvn spring-boot:run
```

The backend server will start on `http://localhost:8080`

#### 3️⃣ Frontend Setup

```bash
# Navigate to frontend directory (from project root)
cd frontend/salon-app

# Install dependencies
npm install

# Start the development server
npm start
```

The Angular application will start on `http://localhost:4200`

### 🗄️ Database Setup

Create a PostgreSQL database for the application:

```sql
CREATE DATABASE salon_db;
```

The application will automatically create the necessary tables on first run using Spring Data JPA.

## 💻 Usage

1. **Access the Application**: Open your browser and navigate to `http://localhost:4200`
2. **Login/Authentication**: Configure authentication in the backend (currently commented out in pom.xml)
3. **Navigate Features**: Use the sidebar to access different modules:
   - Dashboard for KPIs and overview
   - Clients for customer management
   - Employees for staff management
   - Services for service catalog
   - Products for inventory
   - Reservations for appointment booking
   - Reports for analytics
   - Settings for configuration

## 🎯 Key Workflows

### Booking an Appointment
1. Navigate to **Reservations**
2. Select date and time
3. Choose client (or create new)
4. Select employee and service
5. Confirm booking

### Managing Employees
1. Navigate to **Employees**
2. Add/edit employee profiles
3. Assign shifts using the shift management tool
4. Review performance metrics in Reports

### Generating Reports
1. Navigate to **Reports**
2. Select report type (KPI, Revenue, Employee Performance)
3. Choose date range
4. View charts and statistics
5. Export to PDF if needed

## 📊 API Documentation

The backend exposes RESTful APIs for all operations:

- **Clients API**: `/api/clients/*`
- **Employees API**: `/api/employees/*`
- **Services API**: `/api/services/*`
- **Products API**: `/api/products/*`
- **Reservations API**: `/api/reservations/*`
- **Reports API**: `/api/reports/*`
- **Settings API**: `/api/settings/*`

## 🧪 Testing

### Frontend Tests
```bash
cd frontend/salon-app
npm test
```

### Backend Tests
```bash
cd backend/demo
mvn test
```

## 📦 Building for Production

### Frontend Build
```bash
cd frontend/salon-app
npm run build
# Production files will be in dist/
```

### Backend Build
```bash
cd backend/demo
mvn clean package
# JAR file will be in target/
```

## 🤝 Contributing

Contributions are welcome! Please read our [Contributing Guidelines](./CONTRIBUTING.md) for details on our development process, coding standards, and how to submit pull requests.

For current issues and planned improvements, see [ISSUES.md](./ISSUES.md).

This is a proprietary project. Please refer to [LICENCE.md.txt](./LICENCE.md.txt) for detailed information about usage rights and restrictions.

## 📄 License

**ALL RIGHTS RESERVED** - This project is proprietary and confidential intellectual property.

Copyright © 2025-2026 Teodora Nikolic. All rights reserved.

See [LICENCE.md.txt](./LICENCE.md.txt) for full license terms.

## 👤 Author

**Teodora Nikolic**

- GitHub: [@teodora525](https://github.com/teodora525)
- Repository: [salon-demo](https://github.com/teodora525/salon-demo)

## 🙏 Acknowledgments

- Angular team for the excellent framework
- Spring Boot community for enterprise Java tools
- All open-source libraries used in this project

## 📞 Support & Documentation

For questions, issues, or inquiries about this project:

- **Issues & Bugs:** See [ISSUES.md](./ISSUES.md) for known issues and planned improvements
- **Contributing:** Read [CONTRIBUTING.md](./CONTRIBUTING.md) for development guidelines
- **Quick Start:** See [DOCUMENTATION_SUMMARY.md](./DOCUMENTATION_SUMMARY.md) for an overview
- **GitHub Issues:** Use [issue templates](./.github/ISSUE_TEMPLATE/) when creating new issues
- **Contact:** Reach out to the repository owner for general inquiries

---

<div align="center">

**Made with ❤️ for modern salon management**

⭐ Star this repository if you find it interesting!

</div>
