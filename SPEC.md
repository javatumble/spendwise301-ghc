# SpendWise - Cross-Stack Full-Stack Learning Specification

## 1. Purpose
Build the same **Expense Tracker ("SpendWise")** across several distinct architectures.
Goal: compare server-side MVC, decoupled REST + Vanilla JS, and modern SPA + Spring Boot patterns using one identical domain.

## 2. Domain Data Model
### Entity 1: `Account` (table `accounts`)
- `id`: Long (PK, auto-increment)
- `name`: String (Required; unique; 2-50 characters)
- `accountType`: Enum (Required; one of `CASH`, `BANK`, `CREDIT_CARD`; default `BANK`)
- `openingBalance`: Decimal (Required; default `0`; may be negative (e.g. a credit card with a balance owed))
- `active`: Boolean (Optional; default `True`; inactive accounts cannot receive new entries)

### Entity 2: `Category` (table `categories`)
- `id`: Long (PK, auto-increment)
- `name`: String (Required; unique; 2-40 characters)
- `kind`: Enum (Required; one of `EXPENSE`, `INCOME`; default `EXPENSE`; an entry's type must match its category kind)
- `color`: String (Optional; max 7 characters; pattern `^#[0-9A-Fa-f]{6}$`; optional hex colour for charts, e.g. #FF8800)

### Entity 3: `LedgerEntry` (table `ledger_entries`)
- `id`: Long (PK, auto-increment)
- `accountId`: Long (Required; FK -> `Account.id`)
- `categoryId`: Long (Required; FK -> `Category.id`)
- `entryType`: Enum (Required; one of `EXPENSE`, `INCOME`; default `EXPENSE`)
- `amount`: Decimal (Required; min value 0.01; always positive, entryType decides the direction)
- `entryDate`: Date (Required; must not be in the future)
- `merchant`: String (Optional; max 80 characters)
- `description`: String (Optional; max 200 characters)
- `createdAt`: DateTime (auto-set when the entry is recorded)

### Entity 4: `Budget` (table `budgets`)
- `id`: Long (PK, auto-increment)
- `categoryId`: Long (Required; unique; FK -> `Category.id`; one monthly budget per category)
- `monthlyLimit`: Decimal (Required; min value 1)
- `alertPercent`: Integer (Required; value 1..100; default `80`; warn when spending reaches this % of the limit)

## 3. Incremental Build Milestones
### Milestone 1: Health Check, Layout & Read-Only Seed Data
- Load `schema.sql` and `data.sql` on startup into the database.
- Render a navigation bar (`Dashboard` | `Entries` | `Accounts` | `Budgets`) and a table of the latest entries with account, category, merchant, amount and date (expenses in red, income in green).

### Milestone 2: Record & Validate an Entry (Form Handling)
- Add a "New Entry" form (`accountId`, `categoryId`, `entryType`, `amount`, `entryDate`, `merchant`, `description`).
- Reject an amount that is 0 or negative, a date in the future, an inactive account, or a category whose `kind` does not match the entry type, with field-level error messages.
- Redirect or refresh the entry list upon success (Post-Redirect-Get).

### Milestone 3: Filtering, Summaries & Account Balances (Query Params + Aggregation)
- Filter entries by date range, `accountId`, `categoryId` and `entryType`, and search by merchant; sort by date or amount, with pagination.
- Show monthly totals (income, expenses, net) and spending per category for the selected month.
- Show each account balance = `openingBalance` + income - expenses, and keep the displayed figures to two decimal places.

### Milestone 4: Full CRUD, Budgets & Delete Rules
- Edit and delete entries with a confirmation prompt; manage accounts and categories.
- Add budgets: show spent vs `monthlyLimit` for the current month with a progress bar, a warning at `alertPercent` and an over-budget state above 100%.
- Prevent deleting an account or category that still has entries (deactivate the account instead) and show a friendly error.

### Milestone 5: Simple Session / Token Authentication & CSV Export
- Use the demo users in the Demo Authentication section to restrict who can add, edit or delete.
- Add a "Download CSV" of the filtered entries, available to every logged-in role.
- Redirect anonymous visitors to a login page and keep the session across page reloads.

## 4. Demo Authentication
| Username | Password | Role | Permissions |
| :--- | :--- | :--- | :--- |
| `owner` | `owner123` | OWNER | read, create, edit, delete, manage budgets, export CSV |
| `partner` | `partner123` | CONTRIBUTOR | read, add and edit own entries, export CSV (cannot delete or change budgets) |
| `accountant` | `accountant123` | VIEWER | read only and export CSV |
