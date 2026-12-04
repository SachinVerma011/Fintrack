
/* ==========================================
   FINTRACK - GLOBAL THEME MANAGER
=========================================== */

(function () {

    "use strict";

    const STORAGE_KEY = "fintrack-theme";

    const root = document.documentElement;

    const DARK_THEME = "dark";

    const LIGHT_THEME = "light";

    let themeButton = null;

    /* ======================================
       THEME VALIDATION
    ======================================= */

    function isValidTheme(theme) {

        return theme === DARK_THEME ||
               theme === LIGHT_THEME;

    }

    /* ======================================
       READ SAVED THEME
    ======================================= */

    function getSavedTheme() {

        try {

            const savedTheme = localStorage.getItem(

                STORAGE_KEY

            );

            if (isValidTheme(savedTheme)) {

                return savedTheme;

            }

        } catch (error) {

            console.warn(

                "FinTrack: Theme storage is unavailable."

            );

        }

        return DARK_THEME;

    }

    /* ======================================
       SAVE THEME
    ======================================= */

    function saveTheme(theme) {

        try {

            localStorage.setItem(

                STORAGE_KEY,
                theme

            );

        } catch (error) {

            console.warn(

                "FinTrack: Theme preference could not be saved."

            );

        }

    }

    /* ======================================
       SVG ICONS
    ======================================= */

    const SUN_ICON = `

        <svg xmlns="http://www.w3.org/2000/svg"
             viewBox="0 0 24 24"
             fill="none"
             stroke="currentColor"
             stroke-width="1.8"
             stroke-linecap="round"
             stroke-linejoin="round"
             aria-hidden="true">

            <circle cx="12" cy="12" r="4"/>

            <path d="M12 2v2"/>

            <path d="M12 20v2"/>

            <path d="m4.93 4.93 1.42 1.42"/>

            <path d="m17.65 17.65 1.42 1.42"/>

            <path d="M2 12h2"/>

            <path d="M20 12h2"/>

            <path d="m6.35 17.65-1.42 1.42"/>

            <path d="m19.07 4.93-1.42 1.42"/>

        </svg>

    `;

    const MOON_ICON = `

        <svg xmlns="http://www.w3.org/2000/svg"
             viewBox="0 0 24 24"
             fill="none"
             stroke="currentColor"
             stroke-width="1.8"
             stroke-linecap="round"
             stroke-linejoin="round"
             aria-hidden="true">

            <path d="M20.9 13.35A9 9 0 0 1
                     10.65 3.1
                     9 9 0 1 0
                     20.9 13.35Z"/>

        </svg>

    `;

    /* ======================================
       GET CURRENT THEME
    ======================================= */

    function getCurrentTheme() {

        const currentTheme = root.getAttribute(

            "data-theme"

        );

        return isValidTheme(currentTheme)

            ? currentTheme

            : DARK_THEME;

    }

    /* ======================================
       UPDATE BUTTON
    ======================================= */

    function updateThemeButton(theme) {

        if (!themeButton) {

            return;

        }

        const isDark = theme === DARK_THEME;

        themeButton.innerHTML = isDark

            ? SUN_ICON

            : MOON_ICON;

        const label = isDark

            ? "Switch to Light Mode"

            : "Switch to Dark Mode";

        themeButton.setAttribute(

            "aria-label",
            label

        );

        themeButton.setAttribute(

            "title",
            label

        );

    }

    /* ======================================
       CHART THEME COLORS
    ======================================= */

    function getChartColors(theme) {

        const isDark = theme === DARK_THEME;

        return {

            text: isDark

                ? "#cbd5e1"

                : "#334155",

            muted: isDark

                ? "#94a3b8"

                : "#64748b",

            grid: isDark

                ? "rgba(148, 163, 184, 0.12)"

                : "rgba(100, 116, 139, 0.18)",

            surface: isDark

                ? "#151f32"

                : "#ffffff",

            tooltip: isDark

                ? "#0f172a"

                : "#1e293b"

        };

    }

    /* ======================================
       UPDATE EXISTING CHARTS
    ======================================= */

    function updateCharts(theme) {

        if (typeof window.Chart === "undefined") {

            return;

        }

        const colors = getChartColors(theme);

        window.Chart.defaults.color = colors.muted;

        window.Chart.defaults.borderColor = colors.grid;

        const canvases = document.querySelectorAll(

            "canvas"

        );

        canvases.forEach(function (canvas) {

            const chart = window.Chart.getChart(

                canvas

            );

            if (!chart) {

                return;

            }

            chart.options.color = colors.text;

            const scales = chart.options.scales || {};

            Object.keys(scales).forEach(

                function (scaleName) {

                    const scale = scales[scaleName];

                    if (scale.ticks) {

                        scale.ticks.color = colors.muted;

                    }

                    if (scale.grid) {

                        scale.grid.color = colors.grid;

                    }

                    if (scale.title) {

                        scale.title.color = colors.text;

                    }

                }

            );

            const plugins = chart.options.plugins;

            if (plugins) {

                if (

                    plugins.legend &&
                    plugins.legend.labels

                ) {

                    plugins.legend.labels.color =

                        colors.text;

                }

                if (plugins.tooltip) {

                    plugins.tooltip.backgroundColor =

                        colors.tooltip;

                    plugins.tooltip.titleColor =

                        "#ffffff";

                    plugins.tooltip.bodyColor =

                        "#e2e8f0";

                }

                if (plugins.title) {

                    plugins.title.color = colors.text;

                }

            }

            /* Match doughnut chart borders to the panel. */

            if (

                chart.config.type === "doughnut" ||

                chart.config.type === "pie"

            ) {

                chart.data.datasets.forEach(

                    function (dataset) {

                        dataset.borderColor =

                            colors.surface;

                    }

                );

            }

            chart.update("none");

        });

    }

    /* ======================================
       APPLY THEME
    ======================================= */

    function applyTheme(theme, persist) {

        if (!isValidTheme(theme)) {

            theme = DARK_THEME;

        }

        root.setAttribute(

            "data-theme",
            theme

        );

        root.setAttribute(

            "data-bs-theme",
            theme

        );

        if (persist) {

            saveTheme(theme);

        }

        updateThemeButton(theme);

        updateCharts(theme);

        document.dispatchEvent(

            new CustomEvent(

                "fintrack:themechange",

                {

                    detail: {

                        theme: theme

                    }

                }

            )

        );

    }

    /* ======================================
       TOGGLE THEME
    ======================================= */

    function toggleTheme() {

        const currentTheme = getCurrentTheme();

        const nextTheme = currentTheme === DARK_THEME

            ? LIGHT_THEME

            : DARK_THEME;

        applyTheme(nextTheme, true);

    }

    /* ======================================
       CREATE FLOATING THEME BUTTON
    ======================================= */

    function createThemeButton() {

        if (

            document.getElementById(

                "fintrackThemeToggle"

            )

        ) {

            return;

        }

        themeButton = document.createElement(

            "button"

        );

        themeButton.id = "fintrackThemeToggle";

        themeButton.type = "button";

        themeButton.className =

            "fintrack-theme-toggle";

        themeButton.addEventListener(

            "click",

            toggleTheme

        );

        document.body.appendChild(

            themeButton

        );

        updateThemeButton(

            getCurrentTheme()

        );

    }

    /* ======================================
       INITIAL THEME
       Runs before page rendering.
    ======================================= */

    applyTheme(

        getSavedTheme(),

        false

    );

    /* ======================================
       PAGE INITIALIZATION
    ======================================= */

    function initializeTheme() {

        createThemeButton();

        requestAnimationFrame(function () {

            updateCharts(

                getCurrentTheme()

            );

        });

    }

    if (document.readyState === "loading") {

        document.addEventListener(

            "DOMContentLoaded",

            initializeTheme

        );

    } else {

        initializeTheme();

    }

    /* ======================================
       SYNCHRONIZE MULTIPLE BROWSER TABS
    ======================================= */

    window.addEventListener(

        "storage",

        function (event) {

            if (event.key === STORAGE_KEY) {

                const theme = isValidTheme(

                    event.newValue

                )

                    ? event.newValue

                    : DARK_THEME;

                applyTheme(theme, false);

            }

        }

    );

    /* ======================================
       PUBLIC THEME API
    ======================================= */

    window.FinTrackTheme = {

        getTheme: getCurrentTheme,

        setTheme: function (theme) {

            applyTheme(theme, true);

        },

        toggle: toggleTheme,

        refreshCharts: function () {

            updateCharts(

                getCurrentTheme()

            );

        }

    };

})();
