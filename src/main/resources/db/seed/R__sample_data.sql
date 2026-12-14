-- Sample data for trying the API locally. Loaded by Flyway in the `dev` environment only
-- (application-dev.properties adds classpath:db/seed); tests and other environments never see it.
--
-- Repeatable migration: Flyway runs it after the versioned ones, and again whenever this file changes.
-- Every insert is guarded by NOT EXISTS, so re-running it against a file database adds nothing twice.
-- Ids are not hard-coded (identity columns keep counting), rows are looked up by name instead.
--
-- On a fresh database the ids come out as:
--   funds      1 Growth Fund I (USD)   2 Income Fund II (EUR)   3 Legacy Fund (GBP, INACTIVE)
--              4 Opportunity Fund III (USD, no transactions)    5 Closed Fund (USD, soft-deleted)
--   investors  1 Jane Doe   2 John Smith   3 Acme Pension Trust (no email)
--              4 Old Investor (INACTIVE)   5 Pending Investor (no transactions)
--
-- Balances (credits - debits) per investor and fund, all transactions:
--   Growth Fund I   Jane 231875.00   John 149500.00   Acme 496749.50
--   Income Fund II  Jane  74625.00   Acme 289500.00
--   Legacy Fund     John  10000.00   Old Investor 0.00 (only listed with includeZero=true)

-- Funds
INSERT INTO fund (name, base_currency, status)
SELECT 'Growth Fund I', 'USD', 'ACTIVE' WHERE NOT EXISTS (SELECT 1 FROM fund WHERE name = 'Growth Fund I');
INSERT INTO fund (name, base_currency, status)
SELECT 'Income Fund II', 'EUR', 'ACTIVE' WHERE NOT EXISTS (SELECT 1 FROM fund WHERE name = 'Income Fund II');
INSERT INTO fund (name, base_currency, status)
SELECT 'Legacy Fund', 'GBP', 'INACTIVE' WHERE NOT EXISTS (SELECT 1 FROM fund WHERE name = 'Legacy Fund');
INSERT INTO fund (name, base_currency, status)
SELECT 'Opportunity Fund III', 'USD', 'ACTIVE' WHERE NOT EXISTS (SELECT 1 FROM fund WHERE name = 'Opportunity Fund III');
INSERT INTO fund (name, base_currency, status, deleted_time)
SELECT 'Closed Fund', 'USD', 'ACTIVE', CURRENT_TIMESTAMP WHERE NOT EXISTS (SELECT 1 FROM fund WHERE name = 'Closed Fund');

-- Investors
INSERT INTO investor (name, email, status)
SELECT 'Jane Doe', 'jane@example.com', 'ACTIVE' WHERE NOT EXISTS (SELECT 1 FROM investor WHERE name = 'Jane Doe');
INSERT INTO investor (name, email, status)
SELECT 'John Smith', 'john@example.com', 'ACTIVE' WHERE NOT EXISTS (SELECT 1 FROM investor WHERE name = 'John Smith');
INSERT INTO investor (name, email, status)
SELECT 'Acme Pension Trust', NULL, 'ACTIVE' WHERE NOT EXISTS (SELECT 1 FROM investor WHERE name = 'Acme Pension Trust');
INSERT INTO investor (name, email, status)
SELECT 'Old Investor', 'old@example.com', 'INACTIVE' WHERE NOT EXISTS (SELECT 1 FROM investor WHERE name = 'Old Investor');
INSERT INTO investor (name, email, status)
SELECT 'Pending Investor', 'pending@example.com', 'ACTIVE' WHERE NOT EXISTS (SELECT 1 FROM investor WHERE name = 'Pending Investor');

-- Transactions: every type, several months of 2025-2026, two currencies. Currency comes from the fund and
-- direction from the type, exactly as the service would set them.
INSERT INTO fund_transaction (fund_id, investor_id, transaction_type, direction, transaction_date, amount, currency)
SELECT f.id, i.id, v.transaction_type,
       CASE WHEN v.transaction_type IN ('CONTRIBUTION', 'INTEREST_INCOME') THEN 'CREDIT' ELSE 'DEBIT' END,
       CAST(v.transaction_date AS DATE), CAST(v.amount AS NUMERIC(19,2)), f.base_currency
FROM (VALUES
        ('Legacy Fund',    'Old Investor',       'CONTRIBUTION',    '2025-06-01',  '40000.00'),
        ('Legacy Fund',    'John Smith',         'CONTRIBUTION',    '2025-09-01',  '10000.00'),
        ('Legacy Fund',    'Old Investor',       'DISTRIBUTION',    '2025-12-01',  '40000.00'),
        ('Growth Fund I',  'Jane Doe',           'CONTRIBUTION',    '2026-01-15', '250000.00'),
        ('Growth Fund I',  'John Smith',         'CONTRIBUTION',    '2026-02-10', '100000.00'),
        ('Growth Fund I',  'Acme Pension Trust', 'CONTRIBUTION',    '2026-03-05', '500000.00'),
        ('Income Fund II', 'Jane Doe',           'CONTRIBUTION',    '2026-04-01',  '75000.00'),
        ('Income Fund II', 'Acme Pension Trust', 'CONTRIBUTION',    '2026-04-15', '300000.00'),
        ('Growth Fund I',  'John Smith',         'CONTRIBUTION',    '2026-05-05',    '999.99'),
        ('Growth Fund I',  'Jane Doe',           'INTEREST_INCOME', '2026-06-30',   '3125.00'),
        ('Growth Fund I',  'Jane Doe',           'MANAGEMENT_FEE',  '2026-06-30',   '1250.00'),
        ('Growth Fund I',  'John Smith',         'MANAGEMENT_FEE',  '2026-06-30',    '500.00'),
        ('Growth Fund I',  'Acme Pension Trust', 'MANAGEMENT_FEE',  '2026-06-30',   '2500.00'),
        ('Growth Fund I',  'Acme Pension Trust', 'GENERAL_EXPENSE', '2026-09-15',    '750.50'),
        ('Income Fund II', 'Acme Pension Trust', 'INTEREST_INCOME', '2026-09-30',   '4500.00'),
        ('Income Fund II', 'Acme Pension Trust', 'DISTRIBUTION',    '2026-10-15',  '15000.00'),
        ('Income Fund II', 'Jane Doe',           'MANAGEMENT_FEE',  '2026-10-31',    '375.00'),
        ('Growth Fund I',  'Jane Doe',           'DISTRIBUTION',    '2026-11-20',  '20000.00'),
        ('Growth Fund I',  'John Smith',         'CONTRIBUTION',    '2026-12-01',  '50000.00')
     ) AS v(fund_name, investor_name, transaction_type, transaction_date, amount)
JOIN fund f ON f.name = v.fund_name
JOIN investor i ON i.name = v.investor_name
WHERE NOT EXISTS (
        SELECT 1 FROM fund_transaction t
        WHERE t.fund_id = f.id AND t.investor_id = i.id AND t.transaction_type = v.transaction_type
          AND t.transaction_date = CAST(v.transaction_date AS DATE) AND t.amount = CAST(v.amount AS NUMERIC(19,2)))
ORDER BY v.transaction_date, v.fund_name, v.investor_name;

-- One soft-deleted transaction (the 999.99 contribution): GET returns 404 and no list or report counts it.
UPDATE fund_transaction SET deleted_time = CURRENT_TIMESTAMP, updated_time = CURRENT_TIMESTAMP
WHERE amount = 999.99 AND transaction_date = DATE '2026-05-05' AND deleted_time IS NULL;
