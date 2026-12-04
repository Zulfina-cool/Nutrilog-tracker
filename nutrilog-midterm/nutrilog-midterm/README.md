# NutriLog — Учебный трекер питания и воды

Учебное веб-приложение (**Spring Boot REST API + PostgreSQL + HTML/CSS/JavaScript**) для регистрации тестового профиля, расчёта ИМТ и суточных ориентиров по калориям и воде, ведения записей о приёмах пищи и воде, а также просмотра статистики за день и неделю.

> Дисклеймер: проект создан в учебных целях. Используются тестовые/вымышленные данные и нейтральные справочные формулировки. Приложение не использует ИИ и не заменяет консультацию врача или диетолога.

## Состав проекта и архитектура
- **Frontend (`src/main/resources/static/`)**: спокойный интерфейс в светлых и нежно-фиолетовых тонах, встроенные SVG-иконки, клиентский предпросмотр формул в `app.js`, CRUD-формы, карточки сводки и диаграмма через Chart.js.
- **Backend (`src/main/java/com/example/nutrilog/`)**:
  - `controller/ApiController.java` — REST-эндпоинты и обработка ошибок валидации (`400`) и несуществующих ресурсов (`404`).
  - `service/NutritionService.java` — регистрация/вход с SHA-256 хешированием паролей, расчёт ИМТ, калорийности и водного ориентира, агрегация статистики.
  - `model/UserProfile.java` и `model/NutritionEntry.java` — связанные JPA-сущности (`@OneToMany` / `@ManyToOne` по внешнему ключу `profile_id`).

## Настройка PostgreSQL и pgAdmin 4
1. Откройте **pgAdmin 4**, подключитесь к локальному серверу PostgreSQL.
2. Создайте базу данных с именем `nutrilog_db` (правой кнопкой по **Databases** -> **Create** -> **Database...** -> `nutrilog_db`).
3. После первого запуска Spring Boot таблицы `user_profiles` и `nutrition_entries` создадутся автоматически (`spring.jpa.hibernate.ddl-auto=update`).
4. В **pgAdmin 4** вы можете открывать **Query Tool** или **View/Edit Data** для таблиц `user_profiles` и `nutrition_entries`, чтобы проверять или вручную править записи при отладке.

### Переменные окружения (без секретов в репозитории)
- `DB_URL` (по умолчанию `jdbc:postgresql://localhost:5432/nutrilog_db`)
- `DB_USERNAME` (по умолчанию `postgres`)
- `DB_PASSWORD` (задайте свой пароль через переменную окружения в PowerShell перед запуском)

Пример в PowerShell:
```powershell
$env:DB_PASSWORD="ваш_пароль_postgres"
gradle bootRun
```
(Или откройте проект в IntelliJ IDEA и запустите `NutriLogApplication`.)

После запуска откройте в браузере: `http://localhost:8080`.

## Основные REST API эндпоинты
- `POST /api/auth/register` — регистрация профиля и расчёт ориентиров
- `POST /api/auth/login` — вход в профиль
- `GET /api/profiles/{id}` — получение профиля и расчётных показателей
- `PUT /api/profiles/{id}` — обновление параметров и цели с пересчётом ориентиров
- `GET /api/entries?profileId=...&date=YYYY-MM-DD` — список записей за дату
- `POST /api/entries` — создание записи (`MEAL` или `WATER`)
- `PUT /api/entries/{id}` — обновление записи
- `DELETE /api/entries/{id}` — удаление записи
- `GET /api/stats?profileId=...&date=YYYY-MM-DD` — агрегированная статистика за день и 7 дней
- `GET /api/presets` — примеры продуктов и порций
