# ProofBox — Digital Warranty and Receipt Management System

ProofBox is a full-stack web application built with **React.js (Vite + Tailwind CSS)**, **Java Spring Boot**, and **MySQL 8.x** for securely storing digital purchase receipts, automatically classifying product & warranty details via OCR, tracking warranty expiry dates, receiving 30/15/7-day expiry reminders, and maintaining product service & repair history.

## Project Structure

```text
ProofBox/
├── backend/                     # Java Spring Boot REST API (Spring Security + JWT + JPA)
│   ├── src/main/java/com/proofbox/
│   │   ├── config/              # SecurityConfig, JwtService, JwtAuthenticationFilter, GlobalExceptionHandler
│   │   ├── controller/          # Auth, Product, Receipt, ServiceHistory, Notification, Dashboard APIs
│   │   ├── dto/                 # Request/response Java records
│   │   ├── entity/              # User, Product, Receipt, ServiceHistory, Notification, WarrantyStatus
│   │   ├── repository/          # Spring Data JPA repositories
│   │   └── service/             # Business logic, WarrantyCalculator, ReceiptClassificationService, Scheduler
│   ├── .env.example             # Sample backend environment variables
│   └── pom.xml                  # Maven configuration
├── frontend/                    # React.js + Vite + Tailwind CSS + Axios + React Router
│   ├── src/
│   │   ├── components/          # Navbar, Sidebar, Layout, ProductCard, NotificationCard, ReceiptPreviewModal
│   │   ├── context/             # AuthContext (JWT session state)
│   │   ├── pages/               # Login, Register, Dashboard, Products, AddProduct, ProductDetails, ServiceHistory
│   │   ├── services/            # Axios API clients
│   │   └── utils/               # PDF.js + Tesseract.js OCR extractor & formatters
│   ├── .env.example             # Sample frontend environment variables
│   └── package.json
├── database/
│   └── schema.sql               # MySQL 8.x database & table definitions
└── ProofBox_Presentation.pptx   # 12-slide project presentation with UI screenshots & comparison
```

## Key Features

- **User Authentication**: Registration, login, BCrypt password hashing, stateless JWT authentication, and strict per-user data isolation.
- **Smart Receipt OCR & Auto-Classification**: Upload a receipt (`PDF`, `JPG`, `JPEG`, `PNG`, or `WEBP`) on the Add Product screen—client-side PDF.js / Tesseract.js extraction and backend NLP classification automatically fill Product Name, Brand, Category, Purchase Date, Warranty Duration, and Purchase Price.
- **Automatic Warranty Calculation**: Computes `expiry_date = purchase_date + warranty_months` and classifies status as `ACTIVE` (>30 days), `EXPIRING_SOON` (≤30 days), or `EXPIRED`.
- **Secure Multi-Format Receipt Vault**: Validates file magic bytes (`PDF`, `JPEG`, `PNG`, `WEBP`, up to 10 MB), assigns UUID filenames outside public web paths, and serves inline previews & downloads behind JWT ownership checks.
- **Scheduled Expiry Reminders**: Daily Spring Boot scheduler (`@Scheduled`) and on-demand checks generate deduplicated 30-day, 15-day, and 7-day in-app alerts.
- **Service & Repair History**: Track service dates, repair descriptions, and expenses per product or across your entire inventory.
- **Centralized Dashboard**: Real-time counts of total products, active/expiring/expired warranties, portfolio & service spend, recent products, reminders, and recent repairs.

## Prerequisites

- **Java JDK 21+**
- **Maven 3.9+**
- **Node.js 18+ LTS & npm**
- **MySQL 8.x**

## Running Locally

### 1. Set Up MySQL Database

Run [database/schema.sql](database/schema.sql) in MySQL Workbench or via CLI:

```cmd
mysql -u root -p -e "SOURCE database/schema.sql;"
```

### 2. Start the Spring Boot Backend

**Windows Command Prompt (`cmd.exe`):**

```cmd
cd backend
set DB_USERNAME=root
set DB_PASSWORD=your_mysql_password
mvn spring-boot:run
```

**Windows PowerShell:**

```powershell
cd backend
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_mysql_password"
mvn spring-boot:run
```

*(If running offline with pre-cached Maven dependencies, use `mvn -o spring-boot:run`.)*

The API runs at `http://localhost:8080` (`GET /api/health`).

### 3. Start the React Frontend

```cmd
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173** in your browser. The Vite dev server proxies `/api` requests to `http://localhost:8080`.

## Running Tests & Builds

- **Backend unit tests** (`WarrantyCalculatorTest`, `ReceiptClassificationServiceTest`, `ProofBoxServiceUnitTest`):
  ```cmd
  cd backend
  mvn test
  ```
- **Full Spring Boot integration tests** (requires network access for H2 or a configured test DB):
  ```cmd
  cd backend
  mvn test -Pintegration-test -DrunIntegrationTests=true
  ```
- **Frontend production build**:
  ```cmd
  cd frontend
  npm run build
  ```
