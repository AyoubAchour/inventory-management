# Inventory Management System

A modern warehouse inventory management system built with Spring Boot and Thymeleaf, featuring FIFO lot tracking, role-based access control, and comprehensive reporting capabilities.

## Overview

This application provides a complete solution for managing warehouse inventory operations, including receiving stock, shipping orders with automatic FIFO (First-In-First-Out) lot allocation, inventory adjustments, and detailed transaction history tracking. The system includes low-stock alerting, audit logging, and data export functionality.

## Features

### Core Inventory Management
- **Product Management**: Track products with SKU, name, and reorder thresholds
- **Location-Based Storage**: Organize inventory across multiple warehouse locations
- **Lot Tracking**: Full lot number traceability for compliance and quality control
- **FIFO Allocation**: Automatic first-in-first-out lot selection during shipments
- **Inventory Adjustments**: Manual stock corrections with audit trail
- **Optimistic Locking**: Prevents concurrent modification conflicts

### Reporting & Analytics
- **Real-Time Balances**: View current stock levels by product, location, and lot
- **Transaction History**: Complete audit trail of all inventory movements
- **Low-Stock Alerts**: Automatic warnings when inventory falls below reorder points
- **Data Export**: CSV and PDF export for inventory balances and transaction history
- **Advanced Filtering**: Search transactions by type, SKU, location, and date range

### Security & Access Control
- **Spring Security Integration**: Industry-standard authentication and authorization
- **Role-Based Access Control (RBAC)**: Admin and Staff roles with appropriate permissions
- **CSRF Protection**: Built-in protection against cross-site request forgery
- **Audit Logging**: Structured logging of all inventory operations with user attribution

### User Interface
- **Modern Design**: Clean, minimalist UI built with Pico CSS framework
- **Responsive Layout**: Mobile-friendly design that adapts to all screen sizes
- **Intuitive Navigation**: Clear information hierarchy and user workflows
- **Real-Time Feedback**: Success/error messages for all operations

## Technology Stack

### Backend
- **Java 21**: Latest LTS version with modern language features
- **Spring Boot 3.4.9**: Enterprise-grade application framework
- **Spring Data JPA**: Simplified data access with Hibernate ORM
- **Spring Security**: Comprehensive security framework
- **PostgreSQL**: Production database (with H2 for development)
- **Flyway**: Database migration management

### Frontend
- **Thymeleaf**: Server-side template engine
- **Pico CSS**: Lightweight, semantic CSS framework (10KB)
- **HTML5**: Modern semantic markup

### Build & Deployment
- **Maven**: Dependency management and build automation
- **Docker Compose**: Containerized PostgreSQL for development

## Architecture

### Domain Model
```
Product (SKU, name, reorder point)
  ├── Location (warehouse location code)
  │     └── Lot (lot number, created date)
  │           └── InventoryBalance (quantity on hand)
  └── InventoryTransaction (type, quantity, timestamp, actor)
```

### Key Design Patterns
- **Repository Pattern**: Data access abstraction with Spring Data JPA
- **Service Layer**: Business logic encapsulation with transaction management
- **DTO Pattern**: Data transfer objects for view layer
- **Optimistic Locking**: Version-based concurrency control on inventory balances

## Getting Started

### Prerequisites
- Java 21 or higher
- Maven 3.6+
- PostgreSQL 12+ (for production) or Docker (for development)

### Development Setup

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd inventory-management
   ```

2. **Start PostgreSQL (using Docker)**
   ```bash
   docker-compose up -d
   ```

3. **Run the application**
   ```bash
   mvn spring-boot:run
   ```

4. **Access the application**
   - URL: http://localhost:8080
   - Admin credentials: `admin` / `admin123`
   - Staff credentials: `staff` / `staff123`

### Development Profile

The application uses Spring profiles for environment-specific configuration:

- **dev profile** (default): Uses H2 in-memory database with `ddl-auto=update`
- **prod profile**: Uses PostgreSQL with Flyway migrations

To run with the dev profile:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Database Configuration

**Development (H2)**:
```properties
spring.datasource.url=jdbc:h2:mem:inventory
spring.jpa.hibernate.ddl-auto=update
```

**Production (PostgreSQL)**:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/inventory
spring.jpa.hibernate.ddl-auto=validate
spring.flyway.enabled=true
```

## API Endpoints

### Inventory Operations
- `GET /inventory` - View inventory balances and product summaries
- `POST /inventory/receive` - Receive stock into inventory
- `POST /inventory/ship` - Ship stock (FIFO allocation)
- `POST /inventory/adjust` - Adjust inventory quantities

### Transaction History
- `GET /inventory/tx` - View transaction history with filtering
- `GET /inventory/tx/export.csv` - Export transactions to CSV

### Data Export
- `GET /inventory/export.csv` - Export inventory balances to CSV
- `GET /inventory/export.pdf` - Export inventory balances to PDF

### Authentication
- `GET /login` - Login page
- `POST /logout` - Logout endpoint
- `GET /app` - Protected dashboard

## User Roles

### Admin Role
- Full access to all inventory operations
- Receive, ship, and adjust inventory
- View all reports and transaction history
- Export data in CSV and PDF formats

### Staff Role
- View-only access to inventory balances
- View transaction history
- Limited export capabilities

## Testing

Run the test suite:
```bash
mvn test
```

Run with coverage:
```bash
mvn test jacoco:report
```

## Project Structure

```
src/
├── main/
│   ├── java/com/example/inventory/
│   │   ├── config/          # Security and application configuration
│   │   ├── domain/          # JPA entities (Product, Location, Lot, etc.)
│   │   ├── repository/      # Spring Data JPA repositories
│   │   ├── service/         # Business logic and transaction management
│   │   ├── web/             # Controllers and DTOs
│   │   └── InventoryManagementApplication.java
│   └── resources/
│       ├── templates/       # Thymeleaf HTML templates
│       ├── application.yml  # Application configuration
│       └── application-dev.yml
└── test/                    # Unit and integration tests
```

## Configuration

### Application Properties

Key configuration options in `application.yml`:

```yaml
spring:
  datasource:
    url: ${DATABASE_URL:jdbc:postgresql://localhost:5432/inventory}
    username: ${DATABASE_USER:inventory}
    password: ${DATABASE_PASSWORD:secret}
  
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
  
  flyway:
    enabled: true
    locations: classpath:db/migration
```

### Environment Variables

- `DATABASE_URL`: PostgreSQL connection string
- `DATABASE_USER`: Database username
- `DATABASE_PASSWORD`: Database password
- `SPRING_PROFILES_ACTIVE`: Active Spring profile (dev/prod)

## Deployment

### Building for Production

```bash
mvn clean package -DskipTests
```

The executable JAR will be created in `target/inventory-management-0.0.1-SNAPSHOT.jar`

### Running in Production

```bash
java -jar target/inventory-management-0.0.1-SNAPSHOT.jar \
  --spring.profiles.active=prod \
  --spring.datasource.url=jdbc:postgresql://db-host:5432/inventory \
  --spring.datasource.username=inventory_user \
  --spring.datasource.password=secure_password
```

### Docker Deployment

Build the Docker image:
```bash
docker build -t inventory-management:latest .
```

Run with Docker Compose:
```bash
docker-compose -f docker-compose.prod.yml up -d
```

## Security Considerations

- Change default credentials before deploying to production
- Use environment variables for sensitive configuration
- Enable HTTPS in production environments
- Implement proper database user permissions
- Regular security updates for dependencies
- Consider implementing rate limiting for API endpoints

## Performance Optimization

- Database indexes on frequently queried columns (SKU, location code, lot number)
- Optimistic locking prevents database deadlocks
- Connection pooling configured via HikariCP
- Lazy loading for JPA relationships
- Pagination for large transaction history queries

## Monitoring & Logging

The application uses SLF4J with Logback for structured logging:

- **INFO**: Application startup, configuration, and normal operations
- **WARN**: Low-stock alerts and validation warnings
- **ERROR**: Exception handling and system errors
- **AUDIT**: All inventory operations (RECEIVE, SHIP, ADJUST) with user attribution

Example audit log:
```
INFO  c.e.i.service.InventoryService : AUDIT [RECEIVE] actor=admin sku=SKU-001 location=A1 lot=L1 qty=50 oldBalance=0 newBalance=50
```

## Future Enhancements

- RESTful API for external integrations
- Barcode scanning support
- Multi-warehouse support
- Advanced reporting with charts and analytics
- Email notifications for low-stock alerts
- Batch import/export functionality
- Mobile application
- Real-time inventory updates via WebSocket

## Contributing

This is a showcase project demonstrating modern Spring Boot development practices. Contributions are welcome for educational purposes.

## License

This project is provided as-is for educational and portfolio purposes.

## Author

Created as a demonstration of enterprise Java application development with Spring Boot, showcasing best practices in inventory management system design.

## Acknowledgments

- Spring Framework team for excellent documentation
- Pico CSS for the lightweight, semantic CSS framework
- Apache PDFBox for PDF generation capabilities
