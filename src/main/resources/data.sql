MERGE INTO accounts (id, name, account_type, opening_balance, active) KEY(id) VALUES
(1, 'Checking Account', 'BANK', 2500, TRUE),
(2, 'Wallet', 'CASH', 120, TRUE),
(3, 'Visa Card', 'CREDIT_CARD', -300, TRUE);

ALTER TABLE accounts ALTER COLUMN id RESTART WITH 4;

MERGE INTO categories (id, name, kind, color) KEY(id) VALUES
(1, 'Groceries', 'EXPENSE', '#2E9E5B'),
(2, 'Rent', 'EXPENSE', '#C0392B'),
(3, 'Transport', 'EXPENSE', '#2980B9'),
(4, 'Dining Out', 'EXPENSE', '#E67E22'),
(5, 'Salary', 'INCOME', '#16A085'),
(6, 'Freelance', 'INCOME', '#8E44AD');

ALTER TABLE categories ALTER COLUMN id RESTART WITH 7;

MERGE INTO ledger_entries (id, account_id, category_id, entry_type, amount, entry_date, merchant, description, created_at) KEY(id) VALUES
(1, 1, 5, 'INCOME', 3200, DATEADD('DAY', -25, CURRENT_DATE), 'Acme Corp', 'Monthly salary', CURRENT_TIMESTAMP),
(2, 1, 2, 'EXPENSE', 1100, DATEADD('DAY', -24, CURRENT_DATE), 'City Properties', 'Rent', CURRENT_TIMESTAMP),
(3, 1, 1, 'EXPENSE', 86.4, DATEADD('DAY', -20, CURRENT_DATE), 'Green Grocer', NULL, CURRENT_TIMESTAMP),
(4, 3, 4, 'EXPENSE', 42.75, DATEADD('DAY', -15, CURRENT_DATE), 'Luigi''s Trattoria', 'Dinner with friends', CURRENT_TIMESTAMP),
(5, 2, 3, 'EXPENSE', 18, DATEADD('DAY', -12, CURRENT_DATE), 'Metro Transit', 'Weekly pass', CURRENT_TIMESTAMP),
(6, 1, 6, 'INCOME', 450, DATEADD('DAY', -10, CURRENT_DATE), 'Design client', 'Logo project', CURRENT_TIMESTAMP),
(7, 3, 1, 'EXPENSE', 63.15, DATEADD('DAY', -7, CURRENT_DATE), 'Green Grocer', NULL, CURRENT_TIMESTAMP),
(8, 3, 4, 'EXPENSE', 27.5, DATEADD('DAY', -4, CURRENT_DATE), 'Corner Cafe', NULL, CURRENT_TIMESTAMP),
(9, 2, 3, 'EXPENSE', 9.5, DATEADD('DAY', -2, CURRENT_DATE), 'Taxi', NULL, CURRENT_TIMESTAMP),
(10, 1, 1, 'EXPENSE', 54.2, DATEADD('DAY', -1, CURRENT_DATE), 'Fresh Market', NULL, CURRENT_TIMESTAMP);

ALTER TABLE ledger_entries ALTER COLUMN id RESTART WITH 11;

MERGE INTO budgets (id, category_id, monthly_limit, alert_percent) KEY(id) VALUES
(1, 1, 400, 80),
(2, 3, 100, 90),
(3, 4, 120, 75);

ALTER TABLE budgets ALTER COLUMN id RESTART WITH 4;
