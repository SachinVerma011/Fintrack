
/* ==========================================
   FINTRACK - DASHBOARD CHART ENGINE
=========================================== */

"use strict";

document.addEventListener("DOMContentLoaded", function () {

    const data = window.finTrackDashboard;

    if (!data) {

        console.warn("FinTrack dashboard data is unavailable.");

        return;

    }

    if (typeof Chart === "undefined") {

        console.warn("Chart.js could not be loaded.");

        document.querySelectorAll(".chart-container")
            .forEach(function (container) {

                container.textContent =
                    "Charts are currently unavailable. " +
                    "Your financial records remain accessible.";

            });

        return;

    }

    const colors = {

        green: "#22c55e",
        red: "#f43f5e",
        blue: "#3b82f6",
        purple: "#a855f7",
        orange: "#f59e0b",
        teal: "#14b8a6",
        pink: "#ec4899",
        cyan: "#06b6d4",

        text: "#cbd5e1",
        muted: "#94a3b8",
        grid: "rgba(148, 163, 184, 0.12)",
        surface: "#151f32"

    };

    const currencyFormatter = new Intl.NumberFormat(

        "en-IN",

        {

            style: "currency",
            currency: "INR",
            minimumFractionDigits: 2,
            maximumFractionDigits: 2

        }

    );

    const compactFormatter = new Intl.NumberFormat(

        "en-IN",

        {

            notation: "compact",
            maximumFractionDigits: 1

        }

    );

    const reducedMotion = window.matchMedia(

        "(prefers-reduced-motion: reduce)"

    ).matches;

    Chart.defaults.color = colors.muted;

    Chart.defaults.font.family =
        'Inter, "Segoe UI", Arial, sans-serif';

    Chart.defaults.font.size = 12;

    function safeNumber(value) {

        const number = Number(value);

        return Number.isFinite(number) ? number : 0;

    }

    const totalIncome = Math.max(

        0,

        safeNumber(data.totalIncome)

    );

    const totalExpenses = Math.max(

        0,

        safeNumber(data.totalExpenses)

    );

    /* ======================================
       CASH FLOW BAR CHART
    ======================================= */

    const cashFlowCanvas = document.getElementById(

        "cashFlowChart"

    );

    if (cashFlowCanvas) {

        new Chart(cashFlowCanvas, {

            type: "bar",

            data: {

                labels: [

                    "Income",
                    "Expenses"

                ],

                datasets: [

                    {

                        label: "Amount",

                        data: [

                            totalIncome,
                            totalExpenses

                        ],

                        backgroundColor: [

                            "rgba(34, 197, 94, 0.78)",
                            "rgba(244, 63, 94, 0.78)"

                        ],

                        hoverBackgroundColor: [

                            colors.green,
                            colors.red

                        ],

                        borderColor: [

                            colors.green,
                            colors.red

                        ],

                        borderWidth: 1,

                        borderRadius: 9,

                        borderSkipped: false,

                        maxBarThickness: 85

                    }

                ]

            },

            options: {

                responsive: true,

                maintainAspectRatio: false,

                animation: reducedMotion

                    ? false

                    : {

                        duration: 700

                    },

                interaction: {

                    mode: "index",

                    intersect: false

                },

                plugins: {

                    legend: {

                        display: false

                    },

                    tooltip: {

                        backgroundColor: "#0f172a",

                        titleColor: "#ffffff",

                        bodyColor: colors.text,

                        padding: 12,

                        cornerRadius: 8,

                        callbacks: {

                            label: function (context) {

                                return currencyFormatter.format(

                                    context.parsed.y

                                );

                            }

                        }

                    }

                },

                scales: {

                    x: {

                        grid: {

                            display: false

                        },

                        border: {

                            display: false

                        },

                        ticks: {

                            color: colors.text

                        }

                    },

                    y: {

                        beginAtZero: true,

                        border: {

                            display: false

                        },

                        grid: {

                            color: colors.grid

                        },

                        ticks: {

                            padding: 10,

                            callback: function (value) {

                                return "₹" +

                                    compactFormatter.format(value);

                            }

                        }

                    }

                }

            }

        });

    }

    /* ======================================
       CATEGORY EXPENSE DOUGHNUT CHART
    ======================================= */

    const categoryCanvas = document.getElementById(

        "categoryChart"

    );

    const categoryExpenses = data.categoryExpenses || {};

    const entries = Object.entries(categoryExpenses)

        .map(function (entry) {

            return [

                entry[0],

                safeNumber(entry[1])

            ];

        })

        .filter(function (entry) {

            return entry[1] > 0;

        })

        .sort(function (first, second) {

            return second[1] - first[1];

        });

    const categoryLabels = entries.map(function (entry) {

        return entry[0];

    });

    const categoryValues = entries.map(function (entry) {

        return entry[1];

    });

    const categoryTotal = categoryValues.reduce(

        function (sum, amount) {

            return sum + amount;

        },

        0

    );

    const palette = [

        colors.blue,
        colors.purple,
        colors.orange,
        colors.teal,
        colors.red,
        colors.green,
        colors.pink,
        colors.cyan

    ];

    const categoryColors = categoryLabels.map(

        function (label, index) {

            return palette[index % palette.length];

        }

    );

    /* CENTER TEXT PLUGIN */

    const centerTextPlugin = {

        id: "finTrackCenterText",

        afterDraw: function (chart) {

            const chartArea = chart.chartArea;

            if (!chartArea) {

                return;

            }

            const context = chart.ctx;

            const centerX = (

                chartArea.left + chartArea.right

            ) / 2;

            const centerY = (

                chartArea.top + chartArea.bottom

            ) / 2;

            context.save();

            context.textAlign = "center";

            context.textBaseline = "middle";

            context.fillStyle = "#f1f5f9";

            context.font =

                'bold 20px "Segoe UI", Arial, sans-serif';

            context.fillText(

                "₹" + compactFormatter.format(categoryTotal),

                centerX,

                centerY - 9

            );

            context.fillStyle = colors.muted;

            context.font =

                '11px "Segoe UI", Arial, sans-serif';

            context.fillText(

                "Total Expenses",

                centerX,

                centerY + 15

            );

            context.restore();

        }

    };

    if (categoryCanvas && categoryValues.length > 0) {

        new Chart(categoryCanvas, {

            type: "doughnut",

            plugins: [

                centerTextPlugin

            ],

            data: {

                labels: categoryLabels,

                datasets: [

                    {

                        data: categoryValues,

                        backgroundColor: categoryColors,

                        borderColor: colors.surface,

                        borderWidth: 3,

                        hoverOffset: 6,

                        spacing: 2

                    }

                ]

            },

            options: {

                responsive: true,

                maintainAspectRatio: false,

                cutout: "73%",

                animation: reducedMotion

                    ? false

                    : {

                        duration: 700

                    },

                layout: {

                    padding: 5

                },

                plugins: {

                    legend: {

                        position: "bottom",

                        onClick: function () {

                            // Keep the total and distribution consistent.

                        },

                        labels: {

                            color: colors.text,

                            usePointStyle: true,

                            pointStyle: "circle",

                            boxWidth: 8,

                            padding: 15,

                            font: {

                                size: 11

                            }

                        }

                    },

                    tooltip: {

                        backgroundColor: "#0f172a",

                        titleColor: "#ffffff",

                        bodyColor: colors.text,

                        padding: 12,

                        cornerRadius: 8,

                        callbacks: {

                            label: function (context) {

                                const amount = safeNumber(

                                    context.raw

                                );

                                const percentage =

                                    categoryTotal > 0

                                        ? (

                                            amount /

                                            categoryTotal * 100

                                        ).toFixed(2)

                                        : "0.00";

                                return context.label +

                                    ": " +

                                    currencyFormatter.format(amount) +

                                    " (" +

                                    percentage +

                                    "%)";

                            }

                        }

                    }

                }

            }

        });

    } else if (categoryCanvas) {

        const container = categoryCanvas.parentElement;

        container.textContent =

            "No positive expense amounts are available.";

    }

});
