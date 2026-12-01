# SpendWise Learning Log - P3: Vanilla + Spring REST 5.3

Study notes and architectural takeaways recorded per milestone.

## Milestone 1: Health Check, Layout & Read-Only Seed Data

### Files touched

- `src/main/java/com/spendwise/web/AppConfig.java` configures Spring MVC, H2, SQL initialization, JDBC, Jackson Java time support, and static resources.
- `src/main/java/com/spendwise/web/WebAppInitializer.java` registers the DispatcherServlet for external Tomcat 9.
- `src/main/java/com/spendwise/repository/EntryRepository.java` reads the latest joined ledger rows from H2.
- `src/main/java/com/spendwise/web/EntryResponse.java` defines the JSON response shape; `EntryController.java` exposes the list at `/api/entries`.
- `src/main/java/com/spendwise/web/HealthController.java` checks database connectivity at `/api/health`.
- `src/main/webapp/WEB-INF/web.xml` points the application welcome page to `index.html`.
- `src/main/webapp/index.html`, `app.js`, and `styles.css` provide the navigation and responsive latest-entries dashboard.

### Request, data, and rendering flow

Tomcat starts the Spring `WebAppInitializer`; `AppConfig` creates the H2 datasource and runs `schema.sql` followed by `data.sql`. The browser's ES module requests relative `./api/entries`, Spring binds the GET request to `EntryController`, and `EntryRepository` joins the seeded entries to account and category names. Spring serializes the response record as JSON with ISO date values; `app.js` safely escapes text, formats dates and amounts, and marks expenses red and income green. `/api/health` performs a lightweight database query.

### Local test on Windows

Run `mvn test-compile`, then `mvn package`. Deploy `target\spendwise-rest5.war` to Tomcat 9 and start Tomcat. Open `http://localhost:8080/spendwise-rest5/`; verify the seeded latest entries and navigation. Check `http://localhost:8080/spendwise-rest5/api/entries` for the JSON list and `http://localhost:8080/spendwise-rest5/api/health` for `{"status":"UP"}`.

## Milestone 2: Record & Validate an Entry

### Files touched

- `src/main/java/com/spendwise/web/EntryRequest.java` binds entry JSON and declares field constraints for required values, amount, date, and text lengths.
- `src/main/java/com/spendwise/web/EntryController.java` accepts validated POST requests and retains the latest-entry GET endpoint.
- `src/main/java/com/spendwise/web/ApiExceptionHandler.java` returns consistent JSON with field-keyed validation errors.
- `src/main/java/com/spendwise/service/EntryService.java` enforces active-account and category-kind rules before insertion; `EntryValidationException.java` identifies those errors by field.
- `src/main/java/com/spendwise/repository/EntryRepository.java` inserts the validated ledger row. `AccountRepository.java` and `CategoryRepository.java` provide form options and domain lookups.
- `src/main/java/com/spendwise/web/AccountController.java` and `CategoryController.java` expose the active accounts and category options.
- `src/main/java/com/spendwise/web/AppConfig.java` configures javax Bean Validation with Hibernate Validator's built-in message interpolator.
- `src/main/webapp/index.html`, `app.js`, and `styles.css` add the responsive entry form, fetch its options, show field errors, and refresh the entries after a successful save.

### Request binding, validation, and rendering

The form sends JSON to `POST ./api/entries`; Jackson binds it to the `EntryRequest` record. Spring's `@Valid` runs javax Bean Validation for required account, category, type, amount and date, a positive amount with at most two decimal places, a non-future date, and merchant/description limits. `EntryService` then checks that the account is active and that the selected category kind matches `entryType`. `ApiExceptionHandler` returns HTTP 400 with an `errors` object keyed by request field; the ES module attaches those messages to the matching controls. On HTTP 201 the form resets, keeps today's date, and reloads the latest entries, which is the REST client equivalent of Post-Redirect-Get.

### Local test on Windows

Run `mvn test-compile`, then `.\run-local.ps1 deploy` to package and deploy to the configured Tomcat 9 instance. Start Tomcat and open `http://localhost:8080/spendwise-rest5/`. Submit an expense and an income and confirm they appear in Latest entries. To verify server-side rejection, submit `amount: 0`, a future `entryDate`, an inactive account ID, or a category whose kind differs from `entryType` to `POST /spendwise-rest5/api/entries`; each response is HTTP 400 with the relevant field in `errors`.

## Milestone 3: Filtering, Summaries & Account Balances

### Files touched

- `src/main/java/com/spendwise/web/EntryController.java` binds entry query parameters, validates date range and entry type, constrains sorting and pagination, and returns a page response.
- `src/main/java/com/spendwise/repository/EntryRepository.java` applies prepared filters, merchant search, whitelisted sorting, and limit/offset pagination; `EntryPage.java` carries result metadata.
- `src/main/java/com/spendwise/repository/DashboardRepository.java` calculates selected-month totals, category expense totals, and account balances.
- `src/main/java/com/spendwise/service/DashboardService.java` applies month boundaries and two-decimal monetary precision.
- `src/main/java/com/spendwise/web/SummaryController.java`, `DashboardSummary.java`, `MonthlyTotals.java`, `CategorySpending.java`, and `AccountBalance.java` expose the summary response at `/api/summary`.
- `src/main/webapp/index.html`, `app.js`, and `styles.css` add filter controls, pagination, a month selector, income/expense/net figures, category spending bars, and account balances while retaining the entry form.

### Query binding, aggregation, and rendering

The filter form's values are encoded into `GET ./api/entries` query parameters for date range, account, category, entry type, merchant, sort, direction, page, and page size. Spring binds the values to typed controller parameters. User-provided sort values are normalized to a fixed SQL column and direction allowlist; filter values remain JDBC placeholders. The repository returns entries and total-page metadata together. The separate `GET ./api/summary?month=YYYY-MM` request uses a half-open date interval for monthly totals and category expense aggregation, while account balances include each account's opening balance and all recorded income/expenses. The dashboard renders monetary values with exactly two decimal places and lets the user change the summary month without changing the ledger filters.

### Local test on Windows

Run `mvn test-compile`, then `.\run-local.ps1 deploy`; start Tomcat and open `http://localhost:8080/spendwise-rest5/`. Try filtering by date range, account, category, entry type, and merchant; sort by amount in each direction and move between pages. Change the Month control to verify income, expenses, net, and category spending update; verify account balances include opening balances and all ledger activity. The JSON endpoints are `GET /spendwise-rest5/api/entries?entryType=EXPENSE&page=0&size=10&sort=amount&direction=desc` and `GET /spendwise-rest5/api/summary?month=YYYY-MM`.

## Milestone 4: Full CRUD, Budgets & Delete Rules

### Files touched

- `src/main/java/com/spendwise/web/EntryController.java`, `EntryResponse.java`, `src/main/java/com/spendwise/repository/EntryRepository.java`, and `src/main/java/com/spendwise/service/EntryService.java` add entry detail fields and validated update/delete operations.
- `src/main/java/com/spendwise/web/AccountController.java`, `AccountRequest.java`, `AccountRecord.java`, and `src/main/java/com/spendwise/repository/AccountRepository.java` support account management and active/inactive state.
- `src/main/java/com/spendwise/web/CategoryController.java`, `CategoryRequest.java`, `CategoryRecord.java`, and `src/main/java/com/spendwise/repository/CategoryRepository.java` support category management and color validation.
- `src/main/java/com/spendwise/service/DomainConflictException.java` and `src/main/java/com/spendwise/web/ApiExceptionHandler.java` return friendly HTTP 409 errors for duplicates and operations blocked by domain rules.
- `src/main/java/com/spendwise/web/BudgetController.java`, `BudgetRequest.java`, `BudgetStatus.java`, `src/main/java/com/spendwise/repository/BudgetRepository.java`, and `src/main/java/com/spendwise/service/BudgetService.java` implement budget create/update/delete and month-specific spend status.
- `src/main/webapp/index.html`, `app.js`, and `styles.css` add entry row actions, account/category management forms and lists, and budget progress bars with warning and over-budget states.

### Request binding, validation, and rendering

Entry edits use `PUT /api/entries/{id}` with the same validated request record as entry creation; deletes use `DELETE /api/entries/{id}` after browser confirmation. Account and category JSON is bound to validated records before JDBC writes. The repositories check linked entries before deletion: accounts with history must be deactivated, and categories with history cannot be deleted or have their kind changed. Budget requests validate a minimum monthly limit and a 1–100 alert percentage, and only expense categories may have budgets. The budget query joins current-month expenses to each category budget; the service computes percentage, alert threshold, and over-budget flags. Vanilla JavaScript refreshes the relevant data after mutations, formats amounts, and renders capped progress bars with distinct warning and over-budget states.

### Local test on Windows

Run `mvn test-compile`, then `.\run-local.ps1 deploy`; start Tomcat and open `http://localhost:8080/spendwise-rest5/`. Edit and delete entries, confirming deletion in the prompt. Create/edit accounts and categories; try deleting an account/category that has ledger entries and confirm the friendly conflict, then deactivate the account instead. Create a budget for an expense category and set its limit below current spending to see the over-budget state; raise the limit and adjust the alert percentage to verify the warning threshold. Budget data is available from `GET /spendwise-rest5/api/budgets?month=YYYY-MM`.

## Milestone 5: Session Authentication & CSV Export

### Files touched

- `src/main/java/com/spendwise/security/AuthenticationFilter.java` protects dashboard/API requests, redirects anonymous page requests to login, and enforces role permissions; `SessionUser.java` stores the authenticated identity and role.
- `src/main/java/com/spendwise/web/WebAppInitializer.java` registers the servlet filter, and `AuthController.java` implements session login, identity lookup, and logout for the demo users.
- `src/main/resources/schema.sql` adds the entry creator column with an additive H2 migration for an already-initialized database.
- `src/main/java/com/spendwise/web/EntryController.java`, `EntryRequest.java`, `EntryResponse.java`, `src/main/java/com/spendwise/repository/EntryRepository.java`, and `src/main/java/com/spendwise/service/EntryService.java` record creators, enforce contributor ownership, and export all filtered results as CSV.
- `src/main/webapp/login.html`, `login.js`, and `login.css` provide the public sign-in screen; `index.html`, `app.js`, and `styles.css` show role-specific controls, sign out, and download the filtered CSV.

### Request binding, authorization, and rendering

The login form sends JSON to `POST ./api/auth/login`. `AuthController` checks the demo credentials, invalidates any prior session, and stores the username and role in a 30-minute `HttpSession`; `GET ./api/auth/me` restores the identity after reload. The servlet filter redirects anonymous page requests to `login.html`, returns API `401` responses, and denies writes according to role. Owners can manage all entries/accounts/categories/budgets. Contributors can create entries, edit only their own entries, and cannot delete or manage budgets/accounts/categories. Viewers can read and export only. The server stores `created_by` on creation and checks it on every update, so hiding controls in JavaScript is not the security boundary. The export request carries the filter query parameters to `GET ./api/entries/export`; it returns all matching rows rather than just the current page and quotes CSV cells, escaping formula-leading text. The browser uses the session cookie automatically and redirects to sign-in when the session expires.

### Local test on Windows

Run `mvn test-compile`, then `.\run-local.ps1 deploy`; start Tomcat and open `http://localhost:8080/spendwise-rest5/`. The page should redirect to sign-in. Test `owner` / `owner123` for full access, `partner` / `partner123` for adding and editing only partner-created entries, and `accountant` / `accountant123` for read-only access. Reload the page to confirm the session persists, use Sign out to end it, and select Download CSV after applying filters to confirm the downloaded file matches all filtered rows. Verify role restrictions directly through API requests as well as the visible controls.
