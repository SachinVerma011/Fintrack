
package com.expensetracker.service;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.dto.FinancialHealthScoreDto;
import com.expensetracker.dto.FinancialInsightDto;
import com.expensetracker.dto.FinancialInsightsDto;
import com.expensetracker.dto.MonthlyComparisonDto;
import com.expensetracker.entity.User;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class FinancialInsightsService {

    private static final BigDecimal ZERO =
            BigDecimal.ZERO;

    private static final BigDecimal HUNDRED =
            BigDecimal.valueOf(100);

    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern(
                    "MMMM yyyy",
                    Locale.ENGLISH
            );

    private final AnalyticsService analyticsService;

    private final BudgetService budgetService;

    public FinancialInsightsService(
            AnalyticsService analyticsService,
            BudgetService budgetService
    ) {
        this.analyticsService = analyticsService;
        this.budgetService = budgetService;
    }

    // ==========================================
    // MAIN FINANCIAL INSIGHTS ENGINE
    // ==========================================

    public FinancialInsightsDto getFinancialInsights(
            User user,
            int month,
            int year
    ) {

        Objects.requireNonNull(
                user,
                "User is required"
        );

        if (user.getId() == null) {
            throw new IllegalArgumentException(
                    "A registered user is required"
            );
        }

        validatePeriod(month, year);

        YearMonth currentPeriod =
                YearMonth.of(year, month);

        YearMonth previousPeriod =
                currentPeriod.minusMonths(1);

        AnalyticsDto currentAnalytics =
                analyticsService.getAnalytics(
                        user,
                        currentPeriod.getMonthValue(),
                        currentPeriod.getYear()
                );

        AnalyticsDto previousAnalytics =
                analyticsService.getAnalytics(
                        user,
                        previousPeriod.getMonthValue(),
                        previousPeriod.getYear()
                );

        List<BudgetSummaryDto> budgets =
                budgetService.getBudgetSummaries(
                        user,
                        month,
                        year
                );

        MonthlyComparisonDto comparison =
                createMonthlyComparison(
                        currentPeriod,
                        previousPeriod,
                        currentAnalytics,
                        previousAnalytics
                );

        FinancialHealthScoreDto healthScore =
                calculateHealthScore(
                        currentAnalytics,
                        previousAnalytics,
                        budgets
                );

        List<FinancialInsightDto> insights =
                generateInsights(
                        currentPeriod,
                        currentAnalytics,
                        previousAnalytics,
                        budgets,
                        comparison,
                        healthScore
                );

        long positiveInsights =
                countInsights(insights, "SUCCESS");

        long informationalInsights =
                countInsights(insights, "INFO");

        long warningInsights =
                countInsights(insights, "WARNING");

        long criticalInsights =
                countInsights(insights, "CRITICAL");

        return new FinancialInsightsDto(

                user.getName(),

                month,

                year,

                currentPeriod.format(MONTH_FORMAT),

                safe(currentAnalytics.totalIncome()),

                safe(currentAnalytics.totalExpenses()),

                safe(currentAnalytics.netSavings()),

                safe(currentAnalytics.savingsRate()),

                currentAnalytics.highestSpendingCategory(),

                safe(currentAnalytics.highestCategoryAmount()),

                healthScore,

                comparison,

                List.copyOf(insights),

                insights.size(),

                positiveInsights,

                informationalInsights,

                warningInsights,

                criticalInsights
        );
    }

    // ==========================================
    // FINANCIAL HEALTH SCORE
    // ==========================================

    private FinancialHealthScoreDto calculateHealthScore(
            AnalyticsDto current,
            AnalyticsDto previous,
            List<BudgetSummaryDto> budgets
    ) {

        BigDecimal income =
                safe(current.totalIncome());

        BigDecimal expenses =
                safe(current.totalExpenses());

        if (income.signum() <= 0) {

            String description =
                    expenses.signum() > 0

                    ? "Expenses are recorded, but no income "
                    + "is available for this period."

                    : "Record income and financial transactions "
                    + "to calculate your financial health score.";

            return new FinancialHealthScoreDto(

                    null,

                    "INSUFFICIENT_DATA",

                    0,

                    0,

                    0,

                    0,

                    description
            );
        }

        int savingsScore =
                calculateSavingsScore(
                        safe(current.savingsRate())
                );

        int expenseScore =
                calculateExpenseScore(
                        income,
                        expenses
                );

        int budgetScore =
                calculateBudgetScore(budgets);

        int trendScore =
                calculateTrendScore(
                        current,
                        previous
                );

        int totalScore =

                savingsScore

                + expenseScore

                + budgetScore

                + trendScore;

        totalScore =
                Math.max(
                        0,
                        Math.min(100, totalScore)
                );

        String status =
                resolveHealthStatus(totalScore);

        String description =
                resolveHealthDescription(status);

        if (budgets.isEmpty()) {

            description +=
                    " No budget is configured; "
                    + "neutral budget points were applied.";
        }

        if (safe(previous.totalExpenses()).signum() == 0) {

            description +=
                    " No positive previous-month spending "
                    + "baseline is available; "
                    + "neutral trend points were applied.";
        }

        return new FinancialHealthScoreDto(

                totalScore,

                status,

                savingsScore,

                expenseScore,

                budgetScore,

                trendScore,

                description
        );
    }

    // ==========================================
    // SAVINGS SCORE - MAXIMUM 40
    // ==========================================

    private int calculateSavingsScore(
            BigDecimal savingsRate
    ) {

        if (atLeast(savingsRate, 30)) {
            return 40;
        }

        if (atLeast(savingsRate, 20)) {
            return 35;
        }

        if (atLeast(savingsRate, 10)) {
            return 25;
        }

        if (atLeast(savingsRate, 5)) {
            return 15;
        }

        if (savingsRate.signum() > 0) {
            return 10;
        }

        return 0;
    }

    // ==========================================
    // EXPENSE SCORE - MAXIMUM 25
    // ==========================================

    private int calculateExpenseScore(
            BigDecimal income,
            BigDecimal expenses
    ) {

        if (income.signum() <= 0) {
            return 0;
        }

        BigDecimal expenseRatio =
                percentage(expenses, income);

        if (atMost(expenseRatio, 60)) {
            return 25;
        }

        if (atMost(expenseRatio, 75)) {
            return 20;
        }

        if (atMost(expenseRatio, 90)) {
            return 15;
        }

        if (atMost(expenseRatio, 100)) {
            return 5;
        }

        return 0;
    }

    // ==========================================
    // BUDGET SCORE - MAXIMUM 20
    // ==========================================

    private int calculateBudgetScore(
            List<BudgetSummaryDto> budgets
    ) {

        // Neutral score when no budget is configured.

        if (budgets.isEmpty()) {
            return 10;
        }

        int totalPoints = 0;

        for (BudgetSummaryDto budget : budgets) {

            String status = budget.status();

            if ("SAFE".equals(status)) {

                totalPoints += 20;

            } else if ("WARNING".equals(status)) {

                totalPoints += 12;

            } else if ("LIMIT_REACHED".equals(status)) {

                totalPoints += 5;

            } else if ("EXCEEDED".equals(status)) {

                totalPoints += 0;

            } else {

                totalPoints += 10;
            }
        }

        return BigDecimal.valueOf(totalPoints)

                .divide(
                        BigDecimal.valueOf(budgets.size()),
                        0,
                        RoundingMode.HALF_UP
                )

                .intValue();
    }

    // ==========================================
    // SPENDING TREND SCORE - MAXIMUM 15
    // ==========================================

    private int calculateTrendScore(
            AnalyticsDto current,
            AnalyticsDto previous
    ) {

        BigDecimal currentExpenses =
                safe(current.totalExpenses());

        BigDecimal previousExpenses =
                safe(previous.totalExpenses());

        // No valid comparison baseline.

        if (previousExpenses.signum() <= 0) {
            return 8;
        }

        BigDecimal change =
                calculatePercentageChange(
                        currentExpenses,
                        previousExpenses
                );

        if (change == null) {
            return 8;
        }

        if (atMost(change, -10)) {
            return 15;
        }

        if (atMost(change, 0)) {
            return 12;
        }

        if (atMost(change, 10)) {
            return 8;
        }

        if (atMost(change, 25)) {
            return 4;
        }

        return 0;
    }

    // ==========================================
    // HEALTH STATUS
    // ==========================================

    private String resolveHealthStatus(int score) {

        if (score >= 80) {
            return "EXCELLENT";
        }

        if (score >= 60) {
            return "GOOD";
        }

        if (score >= 40) {
            return "MODERATE";
        }

        if (score >= 20) {
            return "NEEDS_IMPROVEMENT";
        }

        return "CRITICAL";
    }

    private String resolveHealthDescription(
            String status
    ) {

        return switch (status) {

            case "EXCELLENT" ->
                    "Your recorded savings, spending and "
                    + "budget indicators are performing well.";

            case "GOOD" ->
                    "Your financial indicators are generally "
                    + "positive, with opportunities to improve.";

            case "MODERATE" ->
                    "Your finances would benefit from improved "
                    + "savings and spending management.";

            case "NEEDS_IMPROVEMENT" ->
                    "Your recorded financial performance "
                    + "requires additional attention.";

            case "CRITICAL" ->
                    "Your recorded financial indicators suggest "
                    + "significant financial pressure.";

            default ->
                    "More financial information is required.";
        };
    }

    // ==========================================
    // MONTH-OVER-MONTH COMPARISON
    // ==========================================

    private MonthlyComparisonDto createMonthlyComparison(
            YearMonth currentPeriod,
            YearMonth previousPeriod,
            AnalyticsDto current,
            AnalyticsDto previous
    ) {

        BigDecimal currentIncome =
                safe(current.totalIncome());

        BigDecimal previousIncome =
                safe(previous.totalIncome());

        BigDecimal currentExpenses =
                safe(current.totalExpenses());

        BigDecimal previousExpenses =
                safe(previous.totalExpenses());

        BigDecimal currentSavings =
                safe(current.netSavings());

        BigDecimal previousSavings =
                safe(previous.netSavings());

        return new MonthlyComparisonDto(

                currentPeriod.format(MONTH_FORMAT),

                previousPeriod.format(MONTH_FORMAT),

                currentIncome,

                previousIncome,

                calculatePercentageChange(
                        currentIncome,
                        previousIncome
                ),

                currentExpenses,

                previousExpenses,

                calculatePercentageChange(
                        currentExpenses,
                        previousExpenses
                ),

                currentSavings,

                previousSavings,

                calculatePercentageChange(
                        currentSavings,
                        previousSavings
                )
        );
    }

    // ==========================================
    // INTELLIGENT RECOMMENDATION ENGINE
    // ==========================================

    private List<FinancialInsightDto> generateInsights(
            YearMonth period,
            AnalyticsDto current,
            AnalyticsDto previous,
            List<BudgetSummaryDto> budgets,
            MonthlyComparisonDto comparison,
            FinancialHealthScoreDto healthScore
    ) {

        List<FinancialInsightDto> insights =
                new ArrayList<>();

        BigDecimal income =
                safe(current.totalIncome());

        BigDecimal expenses =
                safe(current.totalExpenses());

        if (income.signum() == 0
                && expenses.signum() == 0) {

            addInsight(

                    insights,

                    "NO_FINANCIAL_DATA",

                    "GENERAL",

                    "INFO",

                    "Start Your Financial Journey",

                    "No income or expense transactions "
                    + "are available for this reporting period.",

                    "Record your income and expenses "
                    + "to unlock personalized financial insights."
            );

            return insights;
        }

        addIncomeInsights(
                insights,
                current
        );

        addSavingsInsights(
                insights,
                current
        );

        addExpenseInsights(
                insights,
                current
        );

        addBudgetInsights(
                insights,
                budgets
        );

        addTrendInsights(
                insights,
                current,
                previous,
                comparison
        );

        addHealthScoreInsight(
                insights,
                healthScore
        );

        // Current-month data may be incomplete.

        if (period.equals(YearMonth.now())) {

            addInsight(

                    insights,

                    "CURRENT_MONTH_IN_PROGRESS",

                    "GENERAL",

                    "INFO",

                    "Current Month Is In Progress",

                    "This month's financial records may "
                    + "not yet represent a complete month.",

                    "Review month-over-month comparisons "
                    + "again after the month has ended."
            );
        }

        // Display the most important insights first.

        insights.sort(

                Comparator.comparingInt(

                        insight ->
                                severityPriority(
                                        insight.severity()
                                )
                )
        );

        return insights;
    }

    // ==========================================
    // INCOME INSIGHTS
    // ==========================================

    private void addIncomeInsights(
            List<FinancialInsightDto> insights,
            AnalyticsDto analytics
    ) {

        BigDecimal income =
                safe(analytics.totalIncome());

        BigDecimal expenses =
                safe(analytics.totalExpenses());

        if (income.signum() == 0
                && expenses.signum() > 0) {

            addInsight(

                    insights,

                    "NO_RECORDED_INCOME",

                    "INCOME",

                    "WARNING",

                    "No Income Recorded",

                    "You have recorded expenses of "
                    + formatMoney(expenses)
                    + " without recorded income.",

                    "Add your income records to obtain "
                    + "a more accurate financial assessment."
            );
        }
    }

    // ==========================================
    // SAVINGS INSIGHTS
    // ==========================================

    private void addSavingsInsights(
            List<FinancialInsightDto> insights,
            AnalyticsDto analytics
    ) {

        BigDecimal income =
                safe(analytics.totalIncome());

        BigDecimal savings =
                safe(analytics.netSavings());

        BigDecimal savingsRate =
                safe(analytics.savingsRate());

        if (income.signum() <= 0) {
            return;
        }

        if (savings.signum() < 0) {

            addInsight(

                    insights,

                    "NEGATIVE_SAVINGS",

                    "SAVINGS",

                    "CRITICAL",

                    "Monthly Financial Deficit",

                    "Your expenses exceed your income by "
                    + formatMoney(savings.abs())
                    + ".",

                    "Review discretionary expenses and "
                    + "prioritize essential payments."
            );

        } else if (atLeast(savingsRate, 30)) {

            addInsight(

                    insights,

                    "EXCELLENT_SAVINGS",

                    "SAVINGS",

                    "SUCCESS",

                    "Excellent Savings Performance",

                    "Your recorded savings rate is "
                    + formatPercentage(savingsRate)
                    + ".",

                    "Maintain your savings habits and "
                    + "review your emergency savings goals."
            );

        } else if (atLeast(savingsRate, 20)) {

            addInsight(

                    insights,

                    "HEALTHY_SAVINGS",

                    "SAVINGS",

                    "SUCCESS",

                    "Healthy Savings Rate",

                    "You are saving "
                    + formatPercentage(savingsRate)
                    + " of your recorded income.",

                    "Continue monitoring your expenses "
                    + "and maintaining your savings routine."
            );

        } else if (atLeast(savingsRate, 10)) {

            addInsight(

                    insights,

                    "MODERATE_SAVINGS",

                    "SAVINGS",

                    "INFO",

                    "Opportunity to Increase Savings",

                    "Your current savings rate is "
                    + formatPercentage(savingsRate)
                    + ".",

                    "Consider gradually increasing savings "
                    + "where your essential expenses allow."
            );

        } else {

            BigDecimal targetSavings =
                    income.multiply(
                            BigDecimal.valueOf(0.20)
                    );

            BigDecimal savingsGap =
                    targetSavings.subtract(savings)
                            .max(ZERO);

            addInsight(

                    insights,

                    "LOW_SAVINGS_RATE",

                    "SAVINGS",

                    "WARNING",

                    "Low Savings Rate",

                    "Your savings rate is "
                    + formatPercentage(savingsRate)
                    + ". A 20% illustrative savings target "
                    + "would require an additional "
                    + formatMoney(savingsGap)
                    + ".",

                    "Review non-essential spending and "
                    + "choose a realistic savings target."
            );
        }
    }

    // ==========================================
    // EXPENSE MANAGEMENT INSIGHTS
    // ==========================================

    private void addExpenseInsights(
            List<FinancialInsightDto> insights,
            AnalyticsDto analytics
    ) {

        BigDecimal income =
                safe(analytics.totalIncome());

        BigDecimal expenses =
                safe(analytics.totalExpenses());

        if (income.signum() > 0) {

            BigDecimal expenseRatio =
                    percentage(expenses, income);

            if (expenseRatio.compareTo(HUNDRED) > 0) {

                addInsight(

                        insights,

                        "EXPENSES_EXCEED_INCOME",

                        "SPENDING",

                        "CRITICAL",

                        "Expenses Exceed Income",

                        "Your expenses represent "
                        + formatPercentage(expenseRatio)
                        + " of your recorded income.",

                        "Review recurring payments and "
                        + "reduce avoidable expenses."
                );

            } else if (atLeast(expenseRatio, 90)) {

                addInsight(

                        insights,

                        "HIGH_EXPENSE_RATIO",

                        "SPENDING",

                        "WARNING",

                        "High Expense-to-Income Ratio",

                        "You are spending "
                        + formatPercentage(expenseRatio)
                        + " of your recorded income.",

                        "Review your spending categories "
                        + "to identify potential savings."
                );

            } else if (atMost(expenseRatio, 60)) {

                addInsight(

                        insights,

                        "CONTROLLED_EXPENSES",

                        "SPENDING",

                        "SUCCESS",

                        "Controlled Monthly Expenses",

                        "Your recorded expenses represent "
                        + formatPercentage(expenseRatio)
                        + " of your income.",

                        "Continue monitoring expenses "
                        + "and maintaining accurate records."
                );
            }
        }

        BigDecimal highestCategoryAmount =
                safe(analytics.highestCategoryAmount());

        String highestCategory =
                analytics.highestSpendingCategory();

        if (expenses.signum() > 0

                && highestCategoryAmount.signum() > 0

                && highestCategory != null

                && !highestCategory.isBlank()) {

            BigDecimal categoryShare =
                    percentage(
                            highestCategoryAmount,
                            expenses
                    );

            if (atLeast(categoryShare, 50)) {

                addInsight(

                        insights,

                        "HIGH_CATEGORY_CONCENTRATION",

                        "SPENDING",

                        "INFO",

                        "Spending Concentration Detected",

                        highestCategory
                        + " accounts for "
                        + formatPercentage(categoryShare)
                        + " of your recorded expenses.",

                        "Review this category to determine "
                        + "whether any expenses are avoidable."
                );

            } else {

                addInsight(

                        insights,

                        "TOP_SPENDING_CATEGORY",

                        "SPENDING",

                        "INFO",

                        "Highest Spending Category",

                        highestCategory
                        + " is your largest spending category "
                        + "at "
                        + formatMoney(highestCategoryAmount)
                        + ".",

                        "Monitor this category and compare "
                        + "its spending across months."
                );
            }
        }
    }

    // ==========================================
    // SMART BUDGET INSIGHTS
    // ==========================================

    private void addBudgetInsights(
            List<FinancialInsightDto> insights,
            List<BudgetSummaryDto> budgets
    ) {

        if (budgets.isEmpty()) {

            addInsight(

                    insights,

                    "NO_BUDGET_CONFIGURED",

                    "BUDGET",

                    "INFO",

                    "Create Your Monthly Budget",

                    "No budget is configured "
                    + "for the selected month.",

                    "Create an overall or category budget "
                    + "to monitor your spending limits."
            );

            return;
        }

        long safeBudgets = 0;

        for (BudgetSummaryDto budget : budgets) {

            String status = budget.status();

            String category = budget.category();

            String codeSuffix =
                    String.valueOf(budget.id());

            BigDecimal utilization =
                    safe(budget.utilization());

            if ("EXCEEDED".equals(status)) {

                BigDecimal exceededAmount =

                        safe(budget.spentAmount())

                                .subtract(
                                        safe(
                                                budget.budgetAmount()
                                        )
                                )

                                .max(ZERO);

                addInsight(

                        insights,

                        "BUDGET_EXCEEDED_" + codeSuffix,

                        "BUDGET",

                        "CRITICAL",

                        category + " Budget Exceeded",

                        "You have exceeded this budget by "
                        + formatMoney(exceededAmount)
                        + ". Utilization: "
                        + formatPercentage(utilization)
                        + ".",

                        "Review further spending and "
                        + "adjust non-essential expenses."
                );

            } else if ("LIMIT_REACHED".equals(status)) {

                addInsight(

                        insights,

                        "BUDGET_LIMIT_" + codeSuffix,

                        "BUDGET",

                        "WARNING",

                        category + " Budget Limit Reached",

                        "Your budget has reached "
                        + formatPercentage(utilization)
                        + " utilization.",

                        "Avoid additional discretionary "
                        + "spending in this budget."
                );

            } else if ("WARNING".equals(status)) {

                addInsight(

                        insights,

                        "BUDGET_WARNING_" + codeSuffix,

                        "BUDGET",

                        "WARNING",

                        category + " Budget Alert",

                        "You have utilized "
                        + formatPercentage(utilization)
                        + " of your budget.",

                        "Monitor remaining spending "
                        + "to avoid exceeding your limit."
                );

            } else if ("SAFE".equals(status)) {

                safeBudgets++;
            }
        }

        if (safeBudgets == budgets.size()) {

            addInsight(

                    insights,

                    "ALL_BUDGETS_SAFE",

                    "BUDGET",

                    "SUCCESS",

                    "Budgets Under Control",

                    "All " + safeBudgets
                    + " configured budgets are currently "
                    + "within their safe utilization limits.",

                    "Continue tracking expenses "
                    + "against your monthly budgets."
            );
        }
    }

    // ==========================================
    // MONTHLY TREND INSIGHTS
    // ==========================================

    private void addTrendInsights(
            List<FinancialInsightDto> insights,
            AnalyticsDto current,
            AnalyticsDto previous,
            MonthlyComparisonDto comparison
    ) {

        boolean previousDataAvailable =

                safe(previous.totalIncome()).signum() > 0

                || safe(previous.totalExpenses()).signum() > 0;

        if (!previousDataAvailable) {

            addInsight(

                    insights,

                    "NO_PREVIOUS_MONTH_DATA",

                    "TREND",

                    "INFO",

                    "Previous Month Data Unavailable",

                    "There is insufficient previous-month "
                    + "data for a meaningful comparison.",

                    "Maintain consistent financial records "
                    + "across multiple months."
            );

            return;
        }

        BigDecimal expenseChange =
                comparison.expenseChangePercentage();

        if (expenseChange != null) {

            if (atLeast(expenseChange, 20)) {

                addInsight(

                        insights,

                        "EXPENSE_GROWTH_ALERT",

                        "TREND",

                        "WARNING",

                        "Monthly Expenses Increased",

                        "Your recorded expenses increased by "
                        + formatPercentage(expenseChange)
                        + " compared with the previous month.",

                        "Review new or unusually high "
                        + "expenses during this period."
                );

            } else if (atMost(expenseChange, -10)) {

                addInsight(

                        insights,

                        "EXPENSE_REDUCTION",

                        "TREND",

                        "SUCCESS",

                        "Lower Recorded Monthly Spending",

                        "Your recorded expenses decreased by "
                        + formatPercentage(
                                expenseChange.abs()
                        )
                        + " compared with the previous month.",

                        "Check that all expenses are recorded "
                        + "and continue monitoring spending."
                );
            }

        } else if (

                safe(current.totalExpenses()).signum() > 0

                && safe(previous.totalExpenses()).signum() == 0

        ) {

            addInsight(

                    insights,

                    "NEW_EXPENSE_BASELINE",

                    "TREND",

                    "INFO",

                    "New Monthly Spending Baseline",

                    "Expenses are recorded this month, "
                    + "but previous-month expenses were zero.",

                    "Use absolute spending amounts "
                    + "until a valid comparison is available."
            );
        }

        BigDecimal incomeChange =
                comparison.incomeChangePercentage();

        if (incomeChange != null) {

            if (atLeast(incomeChange, 10)) {

                addInsight(

                        insights,

                        "INCOME_GROWTH",

                        "INCOME",

                        "SUCCESS",

                        "Monthly Income Increased",

                        "Your recorded income increased by "
                        + formatPercentage(incomeChange)
                        + " compared with the previous month.",

                        "Review your savings and budget goals "
                        + "based on your updated income."
                );

            } else if (atMost(incomeChange, -10)) {

                addInsight(

                        insights,

                        "INCOME_REDUCTION",

                        "INCOME",

                        "WARNING",

                        "Monthly Income Decreased",

                        "Your recorded income decreased by "
                        + formatPercentage(
                                incomeChange.abs()
                        )
                        + " compared with the previous month.",

                        "Check your income records and "
                        + "review your spending commitments."
                );
            }
        }

        BigDecimal savingsDifference =

                safe(current.netSavings())

                        .subtract(
                                safe(previous.netSavings())
                        );

        if (savingsDifference.signum() > 0) {

            addInsight(

                    insights,

                    "SAVINGS_IMPROVED",

                    "SAVINGS",

                    "SUCCESS",

                    "Net Savings Improved",

                    "Your recorded net savings improved by "
                    + formatMoney(savingsDifference)
                    + " compared with the previous month.",

                    "Continue reviewing your savings "
                    + "and spending performance."
            );

        } else if (savingsDifference.signum() < 0) {

            addInsight(

                    insights,

                    "SAVINGS_DECLINED",

                    "SAVINGS",

                    "WARNING",

                    "Net Savings Declined",

                    "Your recorded net savings decreased by "
                    + formatMoney(
                            savingsDifference.abs()
                    )
                    + " compared with the previous month.",

                    "Review changes in income and expenses "
                    + "to understand the decline."
            );
        }
    }

    // ==========================================
    // FINANCIAL HEALTH RECOMMENDATIONS
    // ==========================================

    private void addHealthScoreInsight(
            List<FinancialInsightDto> insights,
            FinancialHealthScoreDto healthScore
    ) {

        if (healthScore.score() == null) {
            return;
        }

        int score = healthScore.score();

        if (score >= 80) {

            addInsight(

                    insights,

                    "EXCELLENT_FINANCIAL_HEALTH",

                    "HEALTH",

                    "SUCCESS",

                    "Excellent Financial Health Score",

                    "Your FinTrack financial health score "
                    + "is " + score + " out of 100.",

                    "Maintain consistent financial records "
                    + "and review your goals regularly."
            );

        } else if (score < 40) {

            addInsight(

                    insights,

                    "FINANCIAL_HEALTH_ATTENTION",

                    "HEALTH",

                    score < 20 ? "CRITICAL" : "WARNING",

                    "Financial Health Needs Attention",

                    "Your FinTrack financial health score "
                    + "is " + score + " out of 100.",

                    "Review savings, spending and budget "
                    + "indicators to identify improvements."
            );
        }
    }

    // ==========================================
    // INSIGHT CREATION HELPER
    // ==========================================

    private void addInsight(
            List<FinancialInsightDto> insights,
            String code,
            String category,
            String severity,
            String title,
            String message,
            String recommendation
    ) {

        insights.add(

                new FinancialInsightDto(

                        code,

                        category,

                        severity,

                        title,

                        message,

                        recommendation
                )
        );
    }

    // ==========================================
    // INSIGHT PRIORITY
    // ==========================================

    private int severityPriority(String severity) {

        return switch (severity) {

            case "CRITICAL" -> 0;

            case "WARNING" -> 1;

            case "SUCCESS" -> 2;

            case "INFO" -> 3;

            default -> 4;
        };
    }

    private long countInsights(
            List<FinancialInsightDto> insights,
            String severity
    ) {

        return insights.stream()

                .filter(
                        insight ->
                                severity.equals(
                                        insight.severity()
                                )
                )

                .count();
    }

    // ==========================================
    // PERCENTAGE CALCULATIONS
    // ==========================================

    private BigDecimal calculatePercentageChange(
            BigDecimal current,
            BigDecimal previous
    ) {

        current = safe(current);

        previous = safe(previous);

        // Percentage growth is not meaningful
        // for a zero or negative baseline.

        if (previous.signum() <= 0) {
            return null;
        }

        return current

                .subtract(previous)

                .multiply(HUNDRED)

                .divide(
                        previous,
                        2,
                        RoundingMode.HALF_UP
                );
    }

    private BigDecimal percentage(
            BigDecimal numerator,
            BigDecimal denominator
    ) {

        numerator = safe(numerator);

        denominator = safe(denominator);

        if (denominator.signum() <= 0) {
            return ZERO;
        }

        return numerator

                .multiply(HUNDRED)

                .divide(
                        denominator,
                        2,
                        RoundingMode.HALF_UP
                );
    }

    // ==========================================
    // COMMON UTILITY METHODS
    // ==========================================

    private BigDecimal safe(BigDecimal value) {

        return value == null

                ? ZERO

                : value;
    }

    private boolean atLeast(
            BigDecimal value,
            long threshold
    ) {

        return safe(value).compareTo(
                BigDecimal.valueOf(threshold)
        ) >= 0;
    }

    private boolean atMost(
            BigDecimal value,
            long threshold
    ) {

        return safe(value).compareTo(
                BigDecimal.valueOf(threshold)
        ) <= 0;
    }

    private String formatMoney(BigDecimal amount) {

        return String.format(

                Locale.ENGLISH,

                "INR %,.2f",

                safe(amount).setScale(
                        2,
                        RoundingMode.HALF_UP
                )
        );
    }

    private String formatPercentage(
            BigDecimal value
    ) {

        return safe(value)

                .setScale(
                        2,
                        RoundingMode.HALF_UP
                )

                .toPlainString()

                + "%";
    }

    private void validatePeriod(
            int month,
            int year
    ) {

        if (month < 1 || month > 12) {

            throw new IllegalArgumentException(
                    "Month must be between 1 and 12"
            );
        }

        if (year < 2000 || year > 2100) {

            throw new IllegalArgumentException(
                    "Year must be between 2000 and 2100"
            );
        }
    }
}
