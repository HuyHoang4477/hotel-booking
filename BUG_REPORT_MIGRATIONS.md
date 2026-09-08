# Hotel Booking - Bug Report: Database Migration Issues

**Date:** 2026-08-17  
**Status:** ❌ Application FAILED to start after 3 attempts  
**Root Cause:** Persistent Database Migration Conflict - Flyway Migration State Issue  
**Severity:** 🔴 CRITICAL - Blocks application startup

---

## Primary Error (PERSISTENT)

### **ERROR: relation "role" already exists** (SQL State 42P07)

```
Database Error: ERROR: relation "role" already exists
Location: db/migration/V2__create_inventory_tables.sql (Line 3)
Status Code: 42P07
```

**This error persists even after database cleanup attempts.**

---

## Issue Description

The PostgreSQL database contains tables (`role`, and potentially others) that are not tracked by Flyway's migration history. When Spring Boot attempts to initialize, Flyway tries to create these tables again in the V2 migration, causing a conflict.

### Symptoms
- Application fails during Flyway migration initialization
- Error: "relation 'role' already exists"
- Database tables exist but are not recorded in `flyway_schema_history`
- Connection to PostgreSQL database succeeds
- Build process completes successfully
- Runtime error occurs during Spring Boot startup

---

## Root Cause Analysis

### Why This Happens
1. **Orphaned Database State**: The `hotel_booking` database was previously populated with tables (possibly from Docker volume persistence or previous manual migrations)
2. **Missing Flyway History**: The `flyway_schema_history` table either:
   - Was never created (first time migrations tracked)
   - Only tracks V1 but actual tables from V2+ already exist
3. **Baseline Mismatch**: Flyway baselined at V1, but actual schema is at V2+ level
4. **Schema Persistence**: Docker volumes or PostgreSQL data directory retains old schema

### Migration Execution Error Chain
```
Spring Boot Startup (17:21:54)
  ├─ Database Connection: ✓ SUCCESS (admin/admin123)
  ├─ Flyway Initialization: ✓ SUCCESS
  ├─ Flyway Baseline: ✓ CREATED (flyway_schema_history at V1)
  ├─ V2 Migration Execution: ✗ FAILED
  │   └─ CREATE TABLE role → ERROR: relation "role" already exists
  ├─ Transaction Rolled Back
  ├─ Spring Bean Creation FAILED
  │   ├─ entityManagerFactory cannot be created
  │   ├─ userRepository cannot be created  
  │   ├─ customUserDetailsService cannot be created
  │   └─ jwtAuthenticationFilter cannot be created
  └─ Application Startup ABORTED

BUILD FAILURE at 17:21:54+07:00 (Total time: 18.295s)
```

---

## Database State Investigation

### Current Database Schema Issues
✓ **Connected Successfully**: PostgreSQL accepts admin/admin123  
✓ **Database Exists**: hotel_booking database is accessible  
✗ **Schema Conflict**: Tables exist from previous migrations  
✗ **History Missing**: Flyway schema history not properly synced with actual schema  

### Attempted Solutions (All Failed)
1. **Attempt 1**: Set environment variables, ran migration → FAILED (role table exists)
2. **Attempt 2**: Dropped and recreated database → FAILED (tables reappeared)
3. **Attempt 3**: Dropped schema public → FAILED (role table still exists)

**Root Cause of Persistence**: 
- PostgreSQL data directory or Docker volume contains persistent data
- OR: The `psql` DROP SCHEMA commands failed silently
- OR: Database connection pool cached before cleanup
- OR: Different PostgreSQL instance or data directory being used

---

## Technical Details

### Database Connection
```yaml
URL: jdbc:postgresql://localhost:5432/hotel_booking
User: admin
Password: admin123
Driver: org.postgresql.Driver (42.7.4)
```

### Flyway Configuration
```yaml
Enabled: true
Location: classpath:db/migration
Baseline: true (at version 1)
Current Status: FAILED
```

### Expected Migration Sequence
| Step | Version | Status | Issue |
|------|---------|--------|-------|
| 1 | V1__init.sql | ✓ PASSED | Placeholder (SELECT 1) |
| 2 | V2__create_inventory_tables.sql | ✗ FAILED | role table already exists |
| 3-8 | V3-V8 migrations | ⏹️ BLOCKED | Cannot proceed due to V2 failure |

### Failure Point
```sql
-- This statement fails:
CREATE TABLE role (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(30) NOT NULL UNIQUE,
    created_at  TIMESTAMP NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP NOT NULL DEFAULT now()
)
-- Error: relation "role" already exists
```

---

## Environment Configuration

### System Environment Variables (Set in Windows Registry)
```
DB_HOST=localhost
DB_PORT=5432
DB_NAME=hotel_booking
DB_USERNAME=admin
DB_PASSWORD=admin123
REDIS_HOST=localhost
REDIS_PORT=6379
JAVA_HOME=C:\Program Files\Java\jdk-21.0.12
```

### Application Details
- **Framework**: Spring Boot 3.3.4
- **ORM**: Hibernate with JPA
- **Migrations**: Flyway 10.10.0
- **Database**: PostgreSQL 16-alpine (from docker-compose.yml)
- **Java Version**: 21.0.12
- **Tomcat**: 10.1.30 (embedded)
- **Application Port**: 8080

---

## Required Actions to Fix

### ⚠️ IMPORTANT: Database Cleanup Required

Since environment variable cleanup and schema drops haven't worked, you need to **manually clean the PostgreSQL database**:

#### Option A: Using Docker (If using docker-compose)
```bash
# Stop and remove containers (will preserve volume)
docker-compose down

# Remove the volume to delete all data
docker volume rm hotel-booking_postgres_data

# Restart services
docker-compose up -d

# Wait for database to be ready
docker-compose logs -f postgres
```

#### Option B: Using psql (Direct PostgreSQL)
```bash
# Connect as superuser
$env:PGPASSWORD = 'admin123'

# Connect to postgres system database
psql -h localhost -U admin -d postgres

# Inside psql prompt:
postgres=> SELECT pg_terminate_backend(pg_stat_activity.pid)
           FROM pg_stat_activity  
           WHERE pg_stat_activity.datname = 'hotel_booking';

postgres=> DROP DATABASE hotel_booking;
postgres=> CREATE DATABASE hotel_booking WITH OWNER admin;
postgres=> \q
```

#### Option C: Using PostgreSQL GUI (pgAdmin)
1. Connect to localhost:5432 with admin/admin123
2. Right-click `hotel_booking` database → Delete
3. Create new database named `hotel_booking`
4. Set owner to `admin`

#### Option D: Delete PostgreSQL Data Directory
```powershell
# If PostgreSQL is running locally (not Docker)
# Stop PostgreSQL service
Stop-Service PostgreSQL-x64-16 -Force

# Delete data directory (WARNING: destroys all databases)
Remove-Item "C:\Program Files\PostgreSQL\16\data\*" -Recurse -Force

# Restart PostgreSQL  
Start-Service PostgreSQL-x64-16

# Recreate database using psql
$env:PGPASSWORD = 'admin123'
psql -h localhost -U postgres -c "CREATE DATABASE hotel_booking WITH OWNER admin;"
```

---

## Post-Fix Verification

After cleaning the database, run:

```bash
$env:DB_HOST='localhost'
$env:DB_PORT='5432'
$env:DB_NAME='hotel_booking'
$env:DB_USERNAME='admin'
$env:DB_PASSWORD='admin123'
$env:REDIS_HOST='localhost'
$env:REDIS_PORT='6379'
$env:JAVA_HOME='C:\Program Files\Java\jdk-21.0.12'

cd d:\hotel-booking
mvn spring-boot:run
```

### Expected Output After Fix
```
✓ HikariPool-1 - Added connection
✓ Database: PostgreSQL 16.14
✓ Schema history table created
✓ Migration V1: Baseline
✓ Migration V2: create inventory tables
✓ Migration V3: create room availability
✓ Migration V4: add room type base price
✓ Migration V5: create booking table
✓ Migration V6: create payment table
✓ Migration V7: create payment transaction log
✓ Migration V8: create notification log
✓ Tomcat started on port(s): 8080
✓ Started HotelBookingApplication
```

---

## Why Previous Cleanup Attempts Failed

1. **psql commands may have failed silently** - No error feedback
2. **Docker volume persistence** - Data retained even after SQL commands  
3. **Connection pool caching** - Application pool may have cached connections
4. **PostgreSQL service restart needed** - Changes not applied until service restart
5. **Wrong PostgreSQL instance** - Local service vs Docker container
6. **Transaction not committed** - SQL changes may have been rolled back

---

## Files to Review After Fix

- [application.yml](src/main/resources/application.yml) - Database configuration
- [docker-compose.yml](docker-compose.yml) - Docker services setup
- [V2__create_inventory_tables.sql](src/main/resources/db/migration/V2__create_inventory_tables.sql) - Failed migration
- [pom.xml](pom.xml) - Flyway dependency configuration

---

## Summary

| Aspect | Status | Details |
|--------|--------|---------|
| **Code Compilation** | ✓ OK | No Java syntax errors |
| **Maven Build** | ✓ OK | JAR builds successfully |
| **Database Connection** | ✓ OK | PostgreSQL responds to auth |
| **Flyway Initialization** | ✓ OK | Schema history table created |
| **Migration Execution** | ✗ CRITICAL | V2 migration fails (table exists) |
| **Spring Boot Startup** | ✗ CRITICAL | Blocked by Flyway error |
| **Application Runtime** | ✗ N/A | Not reached due to startup failure |

**The issue is NOT a code bug, but a database state management issue.**

Recommended: **Clean the database completely** using Option A (Docker) or Option B (Direct PostgreSQL), then restart the application.

---

**Status Report Generated:** 2026-08-17T17:21:54+07:00  
**Latest Attempt Time:** 30 seconds  
**Attempts Made:** 3  
**Last Error:** "ERROR: relation 'role' already exists"

