# NutriLog — Nutrition and Hydration Tracker

A data-oriented educational web application built with **Spring Boot REST API, PostgreSQL, and HTML/CSS/JavaScript**. NutriLog allows users to create a test profile, calculate Body Mass Index (BMI) along with daily calorie and water targets, log meals and hydration entries (full CRUD), and inspect daily and 7-day statistics.

> **Disclaimer:** This project was developed strictly for educational purposes. It uses fictional/test profiles and neutral, non-medical reference formulas. The application does not use AI and is not a substitute for professional medical or dietary advice.

---

## 1. Topic and Purpose
- **Topic:** Personal Nutrition and Hydration Tracking Web Application (`NutriLog`).
- **Target User:** Students and everyday users who want a simple, calm interface to track daily food intake, water consumption, and progress toward personal wellness goals (weight maintenance, gentle weight loss, or gentle weight gain).
- **Practical Purpose:** Replaces scattered manual notes with a structured web interface backed by a relational PostgreSQL database, providing deterministic formula calculations (BMI, Mifflin-St Jeor calorie target, hydration target) and visual summaries.

---

## 2. Team Members and Contributions
This project was completed by **Zulfina , Alua and Inkar** - students group IT3-2502-DS, covering all architectural layers and deliverables:
- **Frontend & Visualization (`src/main/resources/static/`):** Responsive UI in a calm light-and-lavender palette, inline SVG icons, live JavaScript formula preview (`app.js`), CRUD forms, error/status banners, hydration glass indicators, and a 7-day bar chart powered by Chart.js.
- **Backend REST API (`controller/`, `service/`, `dto/`):** Spring Boot REST endpoints (`GET`, `POST`, `PUT`, `DELETE`), server-side Bean Validation (`@Valid`), SHA-256 password hashing, BMI/calorie/hydration calculation logic, and centralized exception handling (`400 Bad Request`, `404 Not Found`).
- **Database & Persistence (`model/`, `repository/`):** PostgreSQL schema integration via Spring Data JPA, entity relationship modeling (`UserProfile` and `NutritionEntry`), custom JPQL aggregate queries, and verification of data persistence across application restarts.
- **Documentation & Testing:** End-to-end API testing via Postman, database inspection via pgAdmin 4, and project documentation.

---

## 3. Prerequisites and Run Steps

### Prerequisites
- **Java JDK 21** (or compatible JDK configured in Gradle)
- **Gradle** (or IntelliJ IDEA with built-in Gradle support)
- **PostgreSQL 14+** and **pgAdmin 4**
- Modern web browser (Chrome, Edge, Firefox)

### Run Steps
1. Ensure the local PostgreSQL service is running and the `nutrilog_db` database is created (see Section 4).
2. Set the `DB_PASSWORD` environment variable (do not commit credentials to the repository).
3. Start the Spring Boot application:
   - **Via PowerShell:**
     ```powershell
     $env:DB_PASSWORD="your_postgres_password"
     gradle bootRun
     ```
   - **Via IntelliJ IDEA:** Open the project, set `DB_PASSWORD=your_postgres_password` in **Run/Debug Configurations -> Environment variables**, and run `NutriLogApplication`.
4. Open `http://localhost:8080` in your browser.

---

## 4. PostgreSQL Setup and Environment Variable Names

### Database Setup (pgAdmin 4)
1. Open **pgAdmin 4** and connect to your local PostgreSQL server.
2. Right-click **Databases** -> **Create** -> **Database...**, enter `nutrilog_db`, and click **Save**.
3. On first startup, Spring Data JPA (`spring.jpa.hibernate.ddl-auto=update`) automatically creates the `user_profiles` and `nutrition_entries` tables.
4. You can inspect or verify stored rows anytime in **pgAdmin 4** via **Schemas -> public -> Tables -> View/Edit Data**.

### Environment Variables
Configured in `src/main/resources/application.properties` without hardcoded secrets:
- `DB_URL` — JDBC connection URL (default: `jdbc:postgresql://localhost:5432/nutrilog_db`)
- `DB_USERNAME` — PostgreSQL username (default: `postgres`)
- `DB_PASSWORD` — PostgreSQL password (must be supplied via environment variable at runtime)

---

## 5. Data Model and Relationship

The database uses two related JPA entities stored in PostgreSQL:

1. **`user_profiles` (`UserProfile.java`)**
   - **Primary Key (`PK`):** `id` (`BIGSERIAL` / `Long`, auto-generated)
   - **Columns:** `username` (unique), `password_hash` (SHA-256 hex string, excluded from JSON responses via `@JsonIgnore`), `gender`, `age`, `height_cm`, `weight_kg`, `activity_level`, `goal_type`.
2. **`nutrition_entries` (`NutritionEntry.java`)**
   - **Primary Key (`PK`):** `id` (`BIGSERIAL` / `Long`, auto-generated)
   - **Foreign Key (`FK`):** `profile_id` (`BIGINT`, `@ManyToOne`, references `user_profiles.id`)
   - **Columns:** `entry_type` (`MEAL` or `WATER`), `title`, `meal_slot` (`BREAKFAST`, `LUNCH`, `DINNER`, `SNACK`, `WATER`), `amount` (grams or ml), `calories` (kcal), `entry_date` (`DATE`).

**Relationship:** **One-to-Many (`1:N`)** — One `UserProfile` can have many `NutritionEntry` records (`@OneToMany(mappedBy = "profile", cascade = CascadeType.ALL)`). Deleting a profile cascades to its entries, and all entries remain persisted in PostgreSQL across server restarts.

---

## 6. REST API Endpoints and Sample Requests

### Endpoint List
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Register a new profile and calculate BMI, calorie, and water targets |
| `POST` | `/api/auth/login` | Authenticate an existing profile |
| `GET` | `/api/profiles/{id}` | Retrieve profile details and calculated targets |
| `PUT` | `/api/profiles/{id}` | Update profile metrics/goal and recalculate targets |
| `GET` | `/api/entries?profileId={id}&date=YYYY-MM-DD` | Get all meal and water entries for a specific date |
| `POST` | `/api/entries` | Create a new meal (`MEAL`) or hydration (`WATER`) entry |
| `PUT` | `/api/entries/{id}` | Update an existing entry |
| `DELETE` | `/api/entries/{id}` | Delete an entry by ID |
| `GET` | `/api/stats?profileId={id}&date=YYYY-MM-DD` | Get daily totals, remaining targets, and 7-day calorie/water series |
| `GET` | `/api/presets` | Retrieve sample food items and standard portion sizes |

### Sample Requests

**1. Register Profile (`POST /api/auth/register`)**
```json
{
  "username": "anna_demo",
  "password": "demo1234",
  "gender": "FEMALE",
  "age": 21,
  "heightCm": 168.0,
  "weightKg": 60.0,
  "activityLevel": "MODERATE",
  "goalType": "MAINTAIN"
}

```

**2. Create Meal Entry (`POST /api/entries`)**

```json
{
  "profileId": 1,
  "entryType": "MEAL",
  "title": "Oatmeal with berries",
  "mealSlot": "BREAKFAST",
  "amount": 180,
  "calories": 240,
  "entryDate": "2026-12-05"
}

```

**3. Update Entry (`PUT /api/entries/1`)**

```json
{
  "profileId": 1,
  "entryType": "MEAL",
  "title": "Oatmeal with berries and nuts",
  "mealSlot": "BREAKFAST",
  "amount": 200,
  "calories": 310,
  "entryDate": "2026-12-05"
}

```

---

## 7. Data Processing and Visualization

* **Backend Aggregation (`NutritionEntryRepository` & `NutritionService`):**
* Sums daily meal calories (`SUM(e.calories)`) and daily water intake (`SUM(e.amount)`) per user and date via JPQL queries.
* Computes remaining daily calories (`calorieTarget - eatenCalories`) and groups meal calories by meal slot (`BREAKFAST`, `LUNCH`, `DINNER`, `SNACK`).
* Aggregates a 7-day rolling timeline (`weekSeries`) of daily calories and water volume.


* **Frontend Visualization (`index.html` & `app.js`):**
* **Summary Cards:** Display calculated BMI with a neutral descriptive range, daily consumed vs. target calories, and daily water intake.
* **Hydration Glass Indicator:** Dynamically fills up to 8 visual glass icons proportional to the user's daily water goal.
* **7-Day Calorie Bar Chart:** Rendered using **Chart.js** to visualize daily calorie totals retrieved from `/api/stats`.



---

## 8. Sources and Permitted Assistance

* **Frameworks & Libraries:**
* [Spring Boot](https://spring.io/projects/spring-boot) (Web, Data JPA, Validation)
* [PostgreSQL JDBC Driver](https://jdbc.postgresql.org/)
* [Chart.js v4.4.3](https://www.chartjs.org/) (loaded via jsDelivr CDN for bar chart rendering)


* **Formulas:** Standard Body Mass Index ($\text{BMI} = \text{kg} / \text{m}^2$) and Mifflin-St Jeor resting energy expenditure equations adapted for educational reference.
* **Permitted Assistance:** AI assistance was used in accordance with course guidelines to help structure the Spring Boot project skeleton, refine frontend styling/SVG icons, and draft documentation. All code, database mappings, and API flows were reviewed, tested, and verified by the author.

```

```
