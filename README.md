from pathlib import Path
import shutil, zipfile

base = Path("/mnt/data/proofbox_readme_package")
images = base / "images"
images.mkdir(parents=True, exist_ok=True)

src = Path("/mnt/data/image.webp")
dashboard = images / "dashboard.webp"
shutil.copy2(src, dashboard)

readme = r"""# ProofBox — Digital Warranty and Receipt Management System

ProofBox is a full-stack web application built with **React.js (Vite + Tailwind CSS)**, **Java Spring Boot**, and **MySQL 8.x**. It helps users store digital purchase receipts, automatically classify product and warranty details using OCR, track warranty expiry dates, receive 30/15/7-day expiry reminders, and maintain product service and repair history.

## Project Screenshots

### 1. Dashboard
The dashboard gives an overview of registered products, active and expiring warranties, total product value, service spend, recently added products, and expiry reminders.

![ProofBox Dashboard](images/dashboard.webp)

> The dashboard screenshot is included in this package. The other three screenshots (My Products, Add Product, and Service History) were visible in the chat, but were not available as separate image files to include in this download. Add them to `images/` and use the matching Markdown snippets below.

### 2. My Products

![ProofBox My Products](images/my-products.webp)

### 3. Add Product — Smart Receipt Auto-Fill

![ProofBox Add Product](images/add-product.webp)

### 4. Service History

![ProofBox Service History](images/service-history.webp)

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
├── images/                      # Project screenshots used in this README
└── ProofBox_Presentation.pptx   # 12-slide project presentation with UI screenshots & comparison
```

## Key Features

- **User Authentication:** Registration, login, BCrypt password hashing, stateless JWT authentication, and strict per-user data isolation.
- **Smart Receipt OCR & Auto-Classification:** Upload a receipt (`PDF`, `JPG`, `JPEG`, `PNG`, or `WEBP`) on the Add Product screen. Client-side PDF.js / Tesseract.js extraction and backend NLP classification automatically fill product name, brand, category, purchase date, warranty duration, and purchase price.
- **Automatic Warranty Calculation:** Computes `expiry_date = purchase_date + warranty_months` and classifies status as `ACTIVE` (>30 days), `EXPIRING_SOON` (≤30 days), or `EXPIRED`.
- **Secure Multi-Format Receipt Vault:** Validates file magic bytes (`PDF`, `JPEG`, `PNG`, `WEBP`), supports files up to 10 MB, assigns UUID filenames outside public web paths, and serves inline previews and downloads behind JWT ownership checks.
- **Scheduled Expiry Reminders:** A daily Spring Boot scheduler (`@Scheduled`) and on-demand checks generate deduplicated 30-day, 15-day, and 7-day in-app alerts.
- **Service & Repair History:** Track service dates, repair descriptions, and expenses per product or across the entire inventory.
- **Centralized Dashboard:** Displays real-time counts of total products, active/expiring/expired warranties, product value, service spend, recent products, reminders, and recent repairs.

## Tech Stack

- **Frontend:** React.js, Vite, Tailwind CSS, Axios, React Router, PDF.js, Tesseract.js
- **Backend:** Java 21+, Spring Boot, Spring Security, JWT, Spring Data JPA
- **Database:** MySQL 8.x
- **Build Tools:** Maven 3.9+, npm

## Prerequisites

- Java JDK 21+
- Maven 3.9+
- Node.js 18+ LTS and npm
- MySQL 8.x

## Running Locally

### 1. Set Up the MySQL Database

Run `database/schema.sql` in MySQL Workbench, or from the project root using Command Prompt:

```cmd
mysql -u root -p -e "SOURCE database/schema.sql;"
```

### 2. Start the Spring Boot Backend

Open **Command Prompt (Terminal 1)**:

```cmd
cd /d "C:\path\to\ProofBox\backend"
set DB_USERNAME=root
set DB_PASSWORD=your_mysql_password
mvn spring-boot:run
```

The API runs at `http://localhost:8080`. The health endpoint is `GET /api/health`.

If running offline with cached Maven dependencies, use:

```cmd
mvn -o spring-boot:run
```

### 3. Start the React Frontend

Open a **second Command Prompt (Terminal 2)**:

```cmd
cd /d "C:\path\to\ProofBox\frontend"
npm install
npm run dev
```

Open `http://localhost:5173` in your browser. The Vite development server proxies `/api` requests to `http://localhost:8080`.

## Running Tests and Builds

### Backend Unit Tests

Run from the `backend` folder:

```cmd
mvn test
```

### Full Spring Boot Integration Tests

Requires network access for H2 or a configured test database:

```cmd
mvn test -Pintegration-test -DrunIntegrationTests=true
```

### Frontend Production Build

Run from the `frontend` folder:

```cmd
npm run build
```

## Notes

- Keep the backend and frontend terminal windows open while using the application.
- Replace `C:\path\to\ProofBox` with the actual location of your project.
- Do not commit real database passwords, JWT secrets, or other credentials to GitHub. Use environment variables and keep local secret files out of version control.
"""

(base / "README.md").write_text(readme, encoding="utf-8")

zip_path = Path("/mnt/data/ProofBox_README_with_screenshot.zip")
with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_DEFLATED) as z:
    for p in base.rglob("*"):
        if p.is_file():
            z.write(p, p.relative_to(base.parent))

print("Created:", base / "README.md")
print("Created:", zip_path)
