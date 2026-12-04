
document.addEventListener("DOMContentLoaded", function () {

    const data = window.finTrackAnalytics;

    if (!data) {
        console.error("Analytics data is unavailable.");
        return;
    }

    if (typeof Chart === "undefined") {

        console.error("Chart.js failed to load.");

        document.querySelectorAll(".chart-container")
            .forEach(container => {
                container.textContent =
                    "Unable to load chart library. Check your internet connection.";
            });

        return;
    }

    // Global Chart Configuration

    Chart.defaults.font.family =
        "Arial, Helvetica, sans-serif";

    Chart.defaults.color = "#64748b";

    const currencyFormatter = new Intl.NumberFormat("en-IN", {
        style: "currency",
        currency: "INR",
        maximumFractionDigits: 2
    });

    const formatCurrency = value =>
        currencyFormatter.format(value);

    const chartColors = [

        "#2563eb",
        "#16a34a",
        "#f59e0b",
        "#8b5cf6",
        "#ef4444",
        "#06b6d4",
        "#ec4899",
        "#64748b",
        "#14b8a6",
        "#f97316"

    ];

    // Common Tooltip Configuration

    const moneyTooltip = {

        callbacks: {

            label: function (context) {

                return context.dataset.label
                    + ": "
                    + formatCurrency(context.parsed.y);

            }

        }

    };

    // 1. Income vs Expenses Bar Chart

    const incomeExpenseCanvas =
        document.getElementById("incomeExpenseChart");

    if (incomeExpenseCanvas) {

        new Chart(incomeExpenseCanvas, {

            type: "bar",

            data: {

                labels: data.trendLabels,

                datasets: [

                    {
                        label: "Income",
                        data: data.incomeTrend,
                        backgroundColor: "#16a34a",
                        borderRadius: 6,
                        maxBarThickness: 45
                    },

                    {
                        label: "Expenses",
                        data: data.expenseTrend,
                        backgroundColor: "#ef4444",
                        borderRadius: 6,
                        maxBarThickness: 45
                    }

                ]

            },

            options: {

                responsive: true,

                maintainAspectRatio: false,

                interaction: {
                    mode: "index",
                    intersect: false
                },

                plugins: {

                    legend: {
                        position: "bottom"
                    },

                    tooltip: moneyTooltip

                },

                scales: {

                    y: {

                        beginAtZero: true,

                        ticks: {

                            callback: function (value) {
                                return formatCurrency(value);
                            }

                        }

                    },

                    x: {

                        grid: {
                            display: false
                        }

                    }

                }

            }

        });

    }

    // Common Doughnut Chart Function

    function createDoughnutChart(canvasId, labels, values) {

        const canvas =
            document.getElementById(canvasId);

        if (!canvas || !values || values.length === 0) {
            return;
        }

        const numericValues = values.map(Number);

        const total = numericValues.reduce(
            (sum, value) => sum + value,
            0
        );

        new Chart(canvas, {

            type: "doughnut",

            data: {

                labels: labels,

                datasets: [

                    {

                        data: numericValues,

                        backgroundColor: labels.map(
                            (_, index) =>
                                chartColors[index % chartColors.length]
                        ),

                        borderColor: "#ffffff",

                        borderWidth: 3,

                        hoverOffset: 8

                    }

                ]

            },

            options: {

                responsive: true,

                maintainAspectRatio: false,

                cutout: "65%",

                plugins: {

                    legend: {
                        position: "bottom"
                    },

                    tooltip: {

                        callbacks: {

                            label: function (context) {

                                const value =
                                    Number(context.raw);

                                const percentage =
                                    total > 0
                                        ? (value / total * 100).toFixed(1)
                                        : "0.0";

                                return context.label
                                    + ": "
                                    + formatCurrency(value)
                                    + " ("
                                    + percentage
                                    + "%)";

                            }

                        }

                    }

                }

            }

        });

    }

    // 2. Expense Category Doughnut Chart

    createDoughnutChart(

        "expenseChart",

        data.expenseLabels,

        data.expenseValues

    );

    // 3. Income Sources Doughnut Chart

    createDoughnutChart(

        "incomeChart",

        data.incomeLabels,

        data.incomeValues

    );

    // 4. Savings Trend Line Chart

    const savingsCanvas =
        document.getElementById("savingsChart");

    if (savingsCanvas) {

        new Chart(savingsCanvas, {

            type: "line",

            data: {

                labels: data.trendLabels,

                datasets: [

                    {

                        label: "Net Savings",

                        data: data.savingsTrend,

                        borderColor: "#2563eb",

                        backgroundColor: "rgba(37, 99, 235, 0.12)",

                        borderWidth: 3,

                        fill: true,

                        tension: 0.3,

                        pointRadius: 5,

                        pointHoverRadius: 8,

                        pointBackgroundColor: data.savingsTrend.map(
                            value => Number(value) < 0
                                ? "#ef4444"
                                : "#2563eb"
                        )

                    }

                ]

            },

            options: {

                responsive: true,

                maintainAspectRatio: false,

                interaction: {

                    mode: "index",

                    intersect: false

                },

                plugins: {

                    legend: {
                        position: "bottom"
                    },

                    tooltip: moneyTooltip

                },

                scales: {

                    y: {

                        beginAtZero: true,

                        ticks: {

                            callback: function (value) {

                                return formatCurrency(value);

                            }

                        }

                    },

                    x: {

                        grid: {
                            display: false
                        }

                    }

                }

            }

        });

    }

});
