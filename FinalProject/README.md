# MSME Pulse v1.0 – Small Business Operations Intelligence

MSME Pulse is a Java web application built for small retailers, wholesalers, and distributors to centralize **inventory, sales, suppliers, purchases, and operating expenses**, and turn operational records into **reports, CSV exports, and deterministic rule-based insights**.

## Technology Stack (Strict v1.0 Baseline)

| Layer | Technology & Tested Version |
|---|---|
| Language / Bytecode | Java 17 (`javac --release 17` verified on OpenJDK 21.0.12.1) |
| Backend | Jakarta Servlets (`jakarta.servlet.*`), MVC + DAO + Service classes |
| Views | JSP, JSTL (`jakarta.servlet.jsp.jstl-api-3.0.0.jar`, `jakarta.servlet.jsp.jstl-3.0.1.jar`), EL (no scriptlets) |
| Database | MySQL 8.0.46 (`InnoDB`, `utf8mb4`, `DECIMAL` currency, `CHECK` constraints, indexes) |
| Connectivity | JDBC (`mysql-connector-j-8.4.0.jar`), `PreparedStatement`, JDBC transactions |
| Security | `PBKDF2WithHmacSHA256` (120,000 iterations, per-password salt), `HttpSession` rotation, Role Filters, Session-bound CSRF tokens, strict `business_id` tenant scoping |
| Client-side | HTML5, CSS3 (pure CSS bar charts, no third-party chart frameworks), jQuery 3.7.1, jQuery AJAX (`/api/stock-check`) |
| Container | Apache Tomcat 10.1.60 |
| Build Tool | Apache Ant 1.10.18 (`build.xml`, no Maven or Gradle) |

## Project Layout

```text
FinalProject/
├── build.xml                   # Ant build, test, WAR packaging, and Tomcat deploy
├── config/
│   ├── db.properties.example   # Template committed to source control
│   └── db.properties           # Local DB credentials (gitignored)
├── database/
│   ├── schema.sql              # Full MySQL 8.0+ DDL (11 tables, constraints, indexes)
│   └── sample-data.sql         # Multi-tenant demo businesses, users, products, sales, purchases, expenses
├── src/com/msmepulse/
│   ├── model/                  # POJOs & reporting DTOs (BigDecimal money, java.time dates)
│   ├── dao/                    # PreparedStatement JDBC DAOs scoped by business_id
│   ├── service/                # Workflows, JDBC transactions, concurrency locking, InsightService
│   ├── servlet/                # Jakarta Servlet controllers & /api/stock-check JSON endpoint
│   ├── filter/                 # AuthenticationFilter, AuthorizationFilter, CsrfFilter
│   ├── util/                   # DBConnection, PasswordUtil, ValidationUtil, CsrfUtil, DateUtil, CsvUtil, JsonUtil
│   └── exception/              # Domain exception hierarchy
├── test/com/msmepulse/
│   └── MsmePulseTestSuite.java # Automated DAO, Service, Concurrency, Security & Acceptance tests
└── WebContent/
    ├── index.jsp
    ├── assets/css/app.css
    ├── assets/js/jquery-3.7.1.min.js
    ├── assets/js/app.js
    └── WEB-INF/
        ├── web.xml
        ├── lib/                # Required JARs only (no servlet-api.jar packaged)
        └── views/              # Protected JSP views (unreachable directly by browser)
```

## Setup & Deployment Instructions

### 1. Configure Database

Create the `msmepulse` database and optionally load sample data:

```powershell
Get-Content database\schema.sql | mysql -u root -p
Get-Content database\sample-data.sql | mysql -u root -p
```

Copy `config/db.properties.example` to `config/db.properties` and set your local MySQL credentials (or export `MSME_DB_URL`, `MSME_DB_USER`, `MSME_DB_PASSWORD`).

### 1b. Configure SMTP Email (Optional — Gmail STARTTLS)

To enable live email delivery for Business ↔ Admin messaging and automated account status alerts, copy `config/mail.properties.example` to `config/mail.properties` (gitignored), set `mail.enabled=true`, and enter a 16-character Gmail App Password (generated at Google Account → Security → App Passwords). Environment variables `MSME_SMTP_ENABLED`, `MSME_SMTP_HOST`, `MSME_SMTP_PORT`, `MSME_SMTP_USERNAME`, `MSME_SMTP_PASSWORD`, `MSME_SMTP_FROM`, and `MSME_SMTP_FROM_NAME` override file settings. When disabled, messages still work in-app and can be retried once SMTP is configured.

### 2. Build, Run Automated Tests, and Deploy to Tomcat 10.1

Ensure `CATALINA_HOME` points to Apache Tomcat 10.1 (e.g., `C:\apache-tomcat-10.1.60`):

```powershell
ant clean compile
ant test
ant deploy
```

Open **http://localhost:8080/msmepulse/** in your browser.

### 3. Demo Accounts (`sample-data.sql`)

| Role | Email | Password | Business |
|---|---|---|---|
| `OWNER` | `owner@sharmatraders.in` | `Owner@123` | Sharma Traders & Distributors |
| `OWNER` | `owner@vermaelectronics.in` | `Owner@123` | Verma Electronics Hub |
| `ADMIN` | `anuragmaurya9892@gmail.com` | `Admin@123` | MSME Pulse Platform Admin |

## Key Engineering Highlights

- **Transactional Stock Integrity**: `SalesService.createSale` locks referenced product rows in ascending `product_id` order (`SELECT ... FOR UPDATE`), validates active status and stock, snapshots `unit_cost_snapshot`, executes a guarded `UPDATE ... WHERE stock_quantity >= ?`, and records a `SALE` `stock_movements` entry in one atomic JDBC transaction.
- **Purchase State Machine**: Purchases start as `DRAFT` (no stock change), transition to `RECEIVED` inside a row-locked transaction (increasing stock strictly once and blocking duplicate receives), or `CANCELLED`.
- **Tenant Data Isolation**: Every business-owned query derives `business_id` strictly from `HttpSession`, never from untrusted request parameters.
- **Deterministic Insights (`InsightService`)**: Uses Java Collections, Lambdas, Comparators, and Stream API to flag out-of-stock/low-stock items (with stock coverage estimates), slow-moving/no-sale SKUs, declining sales momentum, supplier price increases & multi-supplier price gaps, rising expenses, and top sellers.
