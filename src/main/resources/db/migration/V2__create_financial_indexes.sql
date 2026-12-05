-- FinTrack financial query indexes

CREATE INDEX idx_expenses_user_date
    ON expenses (user_id, date);

CREATE INDEX idx_expenses_user_category_date
    ON expenses (user_id, category, date);

CREATE INDEX idx_incomes_user_date
    ON incomes (user_id, date);

CREATE INDEX idx_incomes_user_category_date
    ON incomes (user_id, category, date);

CREATE INDEX idx_budgets_user_year_month
    ON budgets (user_id, budget_year, budget_month);