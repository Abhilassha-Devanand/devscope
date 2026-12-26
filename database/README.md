# DevScope — Database Setup (MySQL 8 & MySQL Workbench)

## Option A: Automatic via Flyway (Recommended)

1. Open **MySQL Workbench** and connect to your MySQL 8 server.
2. Create the empty database and user:

```sql
CREATE DATABASE IF NOT EXISTS devscope
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'devscope_user'@'localhost' IDENTIFIED BY 'change_me_strong_password';
GRANT ALL PRIVILEGES ON devscope.* TO 'devscope_user'@'localhost';
FLUSH PRIVILEGES;
```

3. Start the Spring Boot backend (`backend/`). Flyway automatically executes:
   - `V1__init_schema.sql` (26 normalized tables)
   - `V2__seed_skills.sql` (46 canonical skills across 9 categories)

## Option B: Manual Inspection in MySQL Workbench

1. Open and execute `database/schema.sql`.
2. Open and execute `backend/src/main/resources/db/migration/V1__init_schema.sql`.
3. Open and execute `database/seed_skills.sql`.
4. To view the ER diagram visually in MySQL Workbench: **Database → Reverse Engineer…** → select `devscope`.

See [`../docs/DATABASE.md`](../docs/DATABASE.md) for the full Mermaid ER diagram and table documentation.
