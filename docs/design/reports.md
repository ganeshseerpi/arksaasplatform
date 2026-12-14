# Design: reports

Status: **implemented** (`ReportController`, feature package `report` in every layer).

Four read-only reports over funds, investors and fund transactions. The resource list endpoints can only
return rows (no sums), so totals and balances would need every page fetched and added up client-side:
slow, inconsistent between pages, and each client re-implementing the credit/debit rules. These
endpoints aggregate in SQL instead.

## Endpoints

| Report | Endpoint | Paginated |
|---|---|---|
| Fund activity for a period | `GET /v1/reports/fund-activity?dateFrom&dateTo[&fundId*][&status]` | yes, funds by name |
| Investor balances as of a date | `GET /v1/reports/investor-balances[?asOf][&investorId][&fundId][&includeZero]` | yes, investor then fund name |
| Monthly fund flows | `GET /v1/funds/{fundId}/monthly-flows?from=YYYY-MM&to=YYYY-MM` | no (max 120 months) |
| Investor statement | `GET /v1/investors/{investorId}/statement?fundId&dateFrom&dateTo` | `lines` only |

The full request/response shapes are in `docs/openapi.yml` (tag `Reports`).

Path choice: reports about one fund or investor are sub-resources of it; reports across many live
under `/v1/reports`.

## Rules
- **Dates** are `transaction_date` (the business date), inclusive at both ends. Months are `YYYY-MM`.
- **Net / balance** = credits − debits (`CONTRIBUTION`, `INTEREST_INCOME` credit; the rest debit).
  Always per fund, so one currency; nothing sums across funds.
- **Deleted** funds, investors and transactions never count (deleted fund/investor → 404 on the
  per-resource reports). **INACTIVE** ones are included: they can still hold balances.
- **Fund activity** lists every live fund matching the filters, with zeros when it had no activity.
- **Investor balances** has one row per (investor, fund) with any transaction up to `asOf` (default:
  today in UTC). Positions that net to 0 are hidden unless `includeZero=true`.
- **Monthly flows** returns every month in the range, empty ones as zeros. `openingCumulative` is the
  net before the first month, so `cumulativeNet` is a running total since the fund's first transaction.
- **Statement** needs `fundId` (one currency). `openingBalance` = net before `dateFrom`; totals and
  `closingBalance` cover the whole period; `lines` is a page of the period's transactions ordered by
  date then id. `runningBalance` is computed in SQL over the whole period before paging, so it is
  right on every page.
- **Ordering is fixed**; there is no `sort` parameter and no created/updated filters.
- Reports reflect the data at request time: editing or deleting an old transaction changes past
  reports (no snapshots or audit history).

## Implementation
- `ReportPersistenceAdapterImpl` runs plain SQL through Micronaut Data's `JdbcOperations` (joins the
  service's transaction; values always bound as parameters). No entity or repository.
- `ReportServiceImpl` checks referenced rows (404), validates month ranges (400), fills empty months and
  computes cumulative/closing balances. Multi-query reports run in one `REPEATABLE READ` read-only
  transaction so opening balance, totals and lines come from the same snapshot.
- Existing indexes `(fund_id, transaction_date)` and `(investor_id, transaction_date)` serve the per-fund
  and per-investor date filters.

## Out of scope
Cross-currency totals / FX, snapshots of past reports, CSV/PDF export, quarterly or yearly buckets
(monthly only), sorting options.
