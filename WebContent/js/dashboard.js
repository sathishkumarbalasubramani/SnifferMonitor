/* =========================================================
   SNIFFER FARM MONITORING DASHBOARD
   ========================================================= */

/* =========================================================
   API CONFIGURATION
   ========================================================= */

const API = "./api/active-issues";

const AI_API = "./api/ai/ask";

const HISTORY_API = "./api/history";

const HISTORY_SUMMARY_API = "./api/history/summary";

const HISTORY_EXPORT_API = "./api/history/export";

const REFRESH_MS = 30000;

const HISTORY_PAGE_SIZE = 50;

/* =========================================================
   ACTIVE ISSUE STATE
   ========================================================= */

let issues = [];

let selectedIssueFilter = "ALL";

let selectedDurationFilter = "ALL";

const issueFilterNames = ["ALL", "CONGESTED", "STALE_UPDATE", "UNKNOWN_STATE", "CHANNEL_MISSING", "PAGE_DOWN"];

const durationFilterNames = [
    {
        value: "ALL",
        label: "ALL",
    },
    {
        value: "UNDER_30",
        label: "< 30 MIN",
    },
    {
        value: "30_TO_60",
        label: "30 MIN - 1 HR",
    },
    {
        value: "1_TO_4_HOURS",
        label: "1 - 4 HRS",
    },
    {
        value: "OVER_4_HOURS",
        label: "> 4 HRS",
    },
];

/* =========================================================
   HISTORY STATE
   ========================================================= */

let historyPage = 1;

let historyTotalPages = 0;

let historyTotalRecords = 0;

let currentHistoryView = "records";

let historyIssueChart = null;

/* =========================================================
   CHART CONFIGURATION
   ========================================================= */

const chartIssueTypes = ["CONGESTED", "STALE_UPDATE", "UNKNOWN_STATE", "CHANNEL_MISSING", "PAGE_DOWN"];

const chartIssueLabels = {
    CONGESTED: "Congested",
    STALE_UPDATE: "Stale Update",
    UNKNOWN_STATE: "Unknown State",
    CHANNEL_MISSING: "Channel Missing",
    PAGE_DOWN: "Page Down",
};

const chartIssueColors = {
    CONGESTED: "#F04438",
    STALE_UPDATE: "#F59E0B",
    UNKNOWN_STATE: "#8B5CF6",
    CHANNEL_MISSING: "#6366F1",
    PAGE_DOWN: "#EC4899",
};

/* =========================================================
	SMART OPERATIONS BRIEF STATE
	========================================================= */

let latestOperationsBrief = null;

/* =========================================================
   ACTIVE ISSUES API
   ========================================================= */

async function loadIssues() {
    clearMainError();

    try {
        const response = await fetch(API, {
            cache: "no-store",
        });

        if (!response.ok) {
            throw new Error("Active issues HTTP " + response.status);
        }

        const data = await response.json();

        issues = Array.isArray(data) ? data : [];

        renderDashboard();

        setText("lastRefresh", "Last refreshed: " + formatCurrentTime());
    } catch (error) {
        console.error("Unable to load active issues", error);

        showMainError("Unable to load current active issues. " + "Please check the dashboard API and Tomcat logs.");
    }
}

/* =========================================================
   ACTIVE DASHBOARD RENDERING
   ========================================================= */

function renderDashboard() {
    renderMetrics();

    renderIssueFilters();

    renderDurationFilters();

    renderIssues();

    renderChannelHealth();
}

/* =========================================================
   KPI METRICS
   ========================================================= */

function renderMetrics() {
    const activeCount = issues.length;

    const congestedCount = issues.filter(function (issue) {
        return getIssueType(issue) === "CONGESTED";
    }).length;

    const staleCount = issues.filter(function (issue) {
        return getIssueType(issue) === "STALE_UPDATE";
    }).length;

    const labs = {};

    issues.forEach(function (issue) {
        const lab = getLab(issue);

        if (lab) {
            labs[lab] = true;
        }
    });

    setText("activeCount", activeCount);

    setText("activeTableCount", activeCount);

    setText("congestedCount", congestedCount);

    setText("staleCount", staleCount);

    setText("labCount", Object.keys(labs).length);
}

/* =========================================================
   ACTIVE ISSUE FILTERS
   ========================================================= */

function renderIssueFilters() {
    const host = document.getElementById("filters");

    if (!host) {
        return;
    }

    host.innerHTML = "";

    issueFilterNames.forEach(function (name) {
        const button = document.createElement("button");

        button.type = "button";

        button.className = "filter" + (selectedIssueFilter === name ? " active" : "");

        button.textContent = name.replace(/_/g, " ");

        button.addEventListener("click", function () {
            selectedIssueFilter = name;

            renderIssueFilters();

            renderIssues();
        });

        host.appendChild(button);
    });
}

/* =========================================================
   DURATION FILTERS
   ========================================================= */

function renderDurationFilters() {
    const host = document.getElementById("durationFilters");

    if (!host) {
        return;
    }

    host.innerHTML = "";

    durationFilterNames.forEach(function (filter) {
        const button = document.createElement("button");

        button.type = "button";

        button.className = "filter" + (selectedDurationFilter === filter.value ? " active" : "");

        button.textContent = filter.label;

        button.addEventListener("click", function () {
            selectedDurationFilter = filter.value;

            renderDurationFilters();

            renderIssues();
        });

        host.appendChild(button);
    });
}

/* =========================================================
   ACTIVE ISSUE TABLE
   ========================================================= */

function renderIssues() {
    const body = document.getElementById("issuesBody");

    if (!body) {
        return;
    }

    body.innerHTML = "";

    const filteredIssues = issues.filter(function (issue) {
        return matchesIssueFilter(issue) && matchesDurationFilter(issue);
    });

    if (filteredIssues.length === 0) {
        renderEmptyActiveIssueRow(body);

        return;
    }

    filteredIssues.forEach(function (issue) {
        const row = document.createElement("tr");

        const issueType = getIssueType(issue);

        const severity = safeText(issue.severity);

        const channel = formatChannel(issue.channel);

        const state = safeText(issue.state || issue.currentState || "ACTIVE");

        row.innerHTML =
            "<td>" +
            "<strong>" +
            escapeHtml(getLab(issue)) +
            "</strong>" +
            "</td>" +
            "<td>" +
            escapeHtml(issue.band) +
            "</td>" +
            "<td>" +
            escapeHtml(channel) +
            "</td>" +
            "<td>" +
            '<span class="badge ' +
            escapeHtml(issueType) +
            '">' +
            escapeHtml(issueType.replace(/_/g, " ")) +
            "</span>" +
            "</td>" +
            "<td>" +
            '<span class="' +
            getSeverityClass(severity) +
            '">' +
            escapeHtml(severity) +
            "</span>" +
            "</td>" +
            '<td class="time-cell">' +
            formatDateTime(issue.firstDetected) +
            "</td>" +
            '<td class="duration-cell">' +
            formatDuration(getDurationSeconds(issue)) +
            "</td>" +
            '<td class="time-cell">' +
            formatDateTime(issue.lastSeen) +
            "</td>" +
            "<td>" +
            '<span class="active-state">' +
            escapeHtml(state) +
            "</span>" +
            "</td>";

        body.appendChild(row);
    });
}

function renderEmptyActiveIssueRow(body) {
    let message;
    if (issues.length === 0) {
        message ="All channels are healthy. <br>" + " No active operational issues detected.";
    } else if (selectedIssueFilter !== "ALL") {
        message ="No " + escapeHtml(selectedIssueFilter.replace(/_/g, " ")) + " issues found for the selected duration.";
    } else {
        message = "No active issues found for the selected duration.";
    }
    body.innerHTML =
        "<tr>" +
            '<td colspan="9">' +
                '<div class="healthy-empty-state">' +
                    '<div class="healthy-empty-icon">✓</div>' +
                    '<div class="healthy-empty-message">' +
                        message +
                    "</div>" +
                "</div>" +
            "</td>" +
        "</tr>";
}

/* =========================================================
   ACTIVE ISSUE FILTER MATCHING
   ========================================================= */

function matchesIssueFilter(issue) {
    if (selectedIssueFilter === "ALL") {
        return true;
    }

    return getIssueType(issue) === selectedIssueFilter;
}

function matchesDurationFilter(issue) {
    if (selectedDurationFilter === "ALL") {
        return true;
    }

    const seconds = getDurationSeconds(issue);

    if (selectedDurationFilter === "UNDER_30") {
        return seconds < 1800;
    }

    if (selectedDurationFilter === "30_TO_60") {
        return seconds >= 1800 && seconds < 3600;
    }

    if (selectedDurationFilter === "1_TO_4_HOURS") {
        return seconds >= 3600 && seconds < 14400;
    }

    if (selectedDurationFilter === "OVER_4_HOURS") {
        return seconds >= 14400;
    }

    return true;
}

/* =========================================================
   CHANNEL HEALTH
   ========================================================= */

function renderChannelHealth() {
    const host = document.getElementById("channelGroups");

    if (!host) {
        return;
    }

    host.innerHTML = "";

    if (issues.length === 0) {
        return;
    }

    const groups = {};

    issues.forEach(function (issue) {
        const lab = getLab(issue);

        const band = safeText(issue.band);

        const groupKey = lab + "|" + band;

        if (!groups[groupKey]) {
            groups[groupKey] = {
                lab: lab,
                band: band,
                issues: [],
            };
        }

        groups[groupKey].issues.push(issue);
    });

    Object.keys(groups)
        .sort()
        .forEach(function (groupKey) {
            const group = groups[groupKey];

            const card = document.createElement("section");

            card.className = "channel-card";

            const header = document.createElement("div");

            header.className = "channel-card-header";

            header.innerHTML =
                "<div>" +
                "<h3>" +
                escapeHtml(group.lab) +
                " • " +
                escapeHtml(group.band) +
                "</h3>" +
                "<p>" +
                "Affected channel health" +
                "</p>" +
                "</div>" +
                "<strong>" +
                group.issues.length +
                " ISSUE" +
                (group.issues.length === 1 ? "" : "S") +
                "</strong>";

            const channels = document.createElement("div");

            channels.className = "channels";

            group.issues
                .slice()
                .sort(compareChannels)
                .forEach(function (issue) {
                    const issueType = getIssueType(issue);

                    const channel = document.createElement("div");

                    channel.className = "channel " + issueType;

                    channel.title = issueType.replace(/_/g, " ") + " • " + formatDuration(getDurationSeconds(issue));

                    channel.innerHTML =
                        "<span>" +
                        escapeHtml(formatChannel(issue.channel)) +
                        "</span>" +
                        "<span>" +
                        escapeHtml(getShortIssueLabel(issueType)) +
                        "</span>" +
                        '<span class="channel-duration">' +
                        escapeHtml(formatDuration(getDurationSeconds(issue))) +
                        "</span>";

                    channels.appendChild(channel);
                });

            card.appendChild(header);

            card.appendChild(channels);

            host.appendChild(card);
        });
}

/* =========================================================
   HISTORY COUNT
   ========================================================= */

async function loadHistoryCount() {
    try {
        const response = await fetch(HISTORY_API + "?page=1&pageSize=1", {
            cache: "no-store",
        });

        if (!response.ok) {
            throw new Error("History count HTTP " + response.status);
        }

        const data = await response.json();

        historyTotalRecords = Number(data.totalRecords || 0);

        setText("historyCount", historyTotalRecords);
    } catch (error) {
        console.error("Unable to refresh historical count", error);
    }
}

/* =========================================================
   HISTORY MODAL
   ========================================================= */

function openHistoryModal() {
    const modal = document.getElementById("historyModal");

    if (!modal) {
        return;
    }

    modal.classList.remove("hidden");

    document.body.classList.add("modal-open");

    showHistoryRecordsView();

    historyPage = 1;

    loadHistory();
}

function closeHistoryModal() {
    const modal = document.getElementById("historyModal");

    if (!modal) {
        return;
    }

    modal.classList.add("hidden");

    document.body.classList.remove("modal-open");
}

/* =========================================================
   RECORDS / INSIGHTS TABS
   ========================================================= */

function showHistoryRecordsView() {
    currentHistoryView = "records";

    setTabState("historyRecordsTab", true);

    setTabState("historyInsightsTab", false);

    showElement("historyRecordsView");

    hideElement("historyInsightsView");
}

function showHistoryInsightsView() {
    currentHistoryView = "insights";

    setTabState("historyRecordsTab", false);

    setTabState("historyInsightsTab", true);

    hideElement("historyRecordsView");

    showElement("historyInsightsView");

    copyRecordFiltersToInsights();

    loadHistoryInsights();
}

function setTabState(id, active) {
    const tab = document.getElementById(id);

    if (!tab) {
        return;
    }

    tab.classList.toggle("active", active);

    tab.setAttribute("aria-selected", active ? "true" : "false");
}

/* =========================================================
   HISTORY RECORD URL
   ========================================================= */

function buildHistoryUrl() {
    const params = new URLSearchParams();

    params.set("page", historyPage);

    params.set("pageSize", HISTORY_PAGE_SIZE);

    appendParameter(params, "from", getInputValue("historyFrom"));

    appendParameter(params, "to", getInputValue("historyTo"));

    appendParameter(params, "lab", getInputValue("historyLab"));

    appendParameter(params, "channel", getInputValue("historyChannel"));

    appendParameter(params, "issue", getInputValue("historyIssue"));

    return HISTORY_API + "?" + params.toString();
}

/* =========================================================
   HISTORY RECORDS
   ========================================================= */

async function loadHistory() {
    const body = document.getElementById("historyBody");

    const errorBox = document.getElementById("historyError");

    hideErrorBox(errorBox);

    if (body) {
        body.innerHTML =
            "<tr>" +
            '<td colspan="9" ' +
            'class="history-loading">' +
            '<span class="history-spinner"></span>' +
            "Loading historical events..." +
            "</td>" +
            "</tr>";
    }

    try {
        const response = await fetch(buildHistoryUrl(), {
            cache: "no-store",
        });

        const data = await readJsonResponse(response);

        if (!response.ok) {
            throw new Error(data.error || "History HTTP " + response.status);
        }

        historyPage = Number(data.page || 1);

        historyTotalPages = Number(data.totalPages || 0);

        historyTotalRecords = Number(data.totalRecords || 0);

        setText("historyCount", historyTotalRecords);

        renderHistoryRows(data.records || []);

        renderHistoryPagination(data);
    } catch (error) {
        console.error("Historical records error", error);

        showErrorBox(errorBox, error.message);

        if (body) {
            body.innerHTML =
                "<tr>" +
                '<td colspan="9" ' +
                'class="history-empty">' +
                "Unable to load historical events" +
                "</td>" +
                "</tr>";
        }
    }
}

function renderHistoryRows(records) {
    const body = document.getElementById("historyBody");

    if (!body) {
        return;
    }

    body.innerHTML = "";

    if (!records || records.length === 0) {
        body.innerHTML =
            "<tr>" + '<td colspan="9" ' + 'class="history-empty">' + "No historical events found" + "</td>" + "</tr>";

        return;
    }

    records.forEach(function (event) {
        const row = document.createElement("tr");

        const issueType = normalizeIssueType(event.alertType);

        const severity = safeText(event.severity);

        row.innerHTML =
            "<td>" +
            "<strong>" +
            escapeHtml(event.lab) +
            "</strong>" +
            "</td>" +
            "<td>" +
            escapeHtml(event.band) +
            "</td>" +
            "<td>" +
            escapeHtml(formatChannel(event.channel)) +
            "</td>" +
            "<td>" +
            '<span class="badge ' +
            escapeHtml(issueType) +
            '">' +
            escapeHtml(issueType.replace(/_/g, " ")) +
            "</span>" +
            "</td>" +
            "<td>" +
            '<span class="' +
            getSeverityClass(severity) +
            '">' +
            escapeHtml(severity) +
            "</span>" +
            "</td>" +
            '<td class="time-cell">' +
            formatDateTime(event.firstDetected) +
            "</td>" +
            '<td class="time-cell recovered-time">' +
            formatDateTime(event.recoveredAt) +
            "</td>" +
            '<td class="duration-cell">' +
            formatDuration(event.durationSeconds) +
            "</td>" +
            "<td>" +
            '<span class="resolved-state">' +
            escapeHtml(event.finalState) +
            "</span>" +
            "</td>";

        body.appendChild(row);
    });
}

/* =========================================================
   HISTORY PAGINATION
   ========================================================= */

function renderHistoryPagination(data) {
    const previousButton = document.getElementById("historyPreviousBtn");

    const nextButton = document.getElementById("historyNextBtn");

    const pageInfo = document.getElementById("historyPageInfo");

    const range = document.getElementById("historyRange");

    const page = Number(data.page || 1);

    const pageSize = Number(data.pageSize || HISTORY_PAGE_SIZE);

    const total = Number(data.totalRecords || 0);

    const totalPages = Number(data.totalPages || 0);

    if (previousButton) {
        previousButton.disabled = !data.hasPrevious;
    }

    if (nextButton) {
        nextButton.disabled = !data.hasNext;
    }

    if (pageInfo) {
        pageInfo.textContent = totalPages > 0 ? "Page " + page + " of " + totalPages : "Page 0 of 0";
    }

    if (range) {
        if (total === 0) {
            range.textContent = "Showing 0 records";
        } else {
            const start = (page - 1) * pageSize + 1;

            const end = Math.min(page * pageSize, total);

            range.textContent = "Showing " + start + "-" + end + " of " + total;
        }
    }
}

function previousHistoryPage() {
    if (historyPage > 1) {
        historyPage--;

        loadHistory();
    }
}

function nextHistoryPage() {
    if (historyPage < historyTotalPages) {
        historyPage++;

        loadHistory();
    }
}

/* =========================================================
   HISTORY RECORD SEARCH
   ========================================================= */

function searchHistory() {
    historyPage = 1;

    loadHistory();
}

function clearHistoryFilters() {
    setInputValue("historyFrom", "");

    setInputValue("historyTo", "");

    setInputValue("historyLab", "");

    setInputValue("historyChannel", "");

    setInputValue("historyIssue", "");

    historyPage = 1;

    loadHistory();
}

/* =========================================================
   INSIGHTS URL
   ========================================================= */

function buildInsightsUrl() {
    const params = new URLSearchParams();

    appendParameter(params, "from", getInputValue("insightsFrom"));

    appendParameter(params, "to", getInputValue("insightsTo"));

    appendParameter(params, "lab", getInputValue("insightsLab"));

    appendParameter(params, "channel", getInputValue("insightsChannel"));

    appendParameter(params, "issue", getInputValue("insightsIssue"));

    const query = params.toString();

    return query ? HISTORY_SUMMARY_API + "?" + query : HISTORY_SUMMARY_API;
}

/* =========================================================
   INSIGHTS DATA
   ========================================================= */

async function loadHistoryInsights() {
    const errorBox = document.getElementById("insightsError");

    hideErrorBox(errorBox);

    setText("insightsTotal", "...");

    setText("donutTotal", "...");

    const legend = document.getElementById("historyChartLegend");

    if (legend) {
        legend.innerHTML =
            '<div class="insight-empty">' + '<span class="history-spinner"></span>' + "Generating chart..." + "</div>";
    }

    try {
        if (typeof Chart === "undefined") {
            throw new Error("Chart.js is not loaded. " + "Check assets/js/chart.umd.min.js.");
        }

        const response = await fetch(buildInsightsUrl(), {
            cache: "no-store",
        });

        const data = await readJsonResponse(response);

        if (!response.ok) {
            throw new Error(data.error || "History summary HTTP " + response.status);
        }

        const total = Number(data.totalEvents || 0);

        const issueCounts = data.issueCounts || {};

        setText("insightsTotal", total);

        setText("donutTotal", total);

        updateInsightsDescription();

        renderIssueDonutChart(issueCounts, total);

        renderChartLegend(issueCounts, total);
    } catch (error) {
        console.error("Historical insights error", error);

        showErrorBox(errorBox, error.message);

        setText("insightsTotal", 0);

        setText("donutTotal", 0);

        if (legend) {
            legend.innerHTML = '<div class="insight-empty">' + "Unable to generate historical insights" + "</div>";
        }
    }
}

/* =========================================================
   DONUT CHART
   ========================================================= */

function renderIssueDonutChart(issueCounts, total) {
    const canvas = document.getElementById("historyIssueChart");

    if (!canvas) {
        return;
    }

    const labels = [];

    const values = [];

    const colors = [];

    chartIssueTypes.forEach(function (issueType) {
        labels.push(chartIssueLabels[issueType]);

        values.push(Number(issueCounts[issueType] || 0));

        colors.push(chartIssueColors[issueType]);
    });

    if (historyIssueChart) {
        historyIssueChart.destroy();

        historyIssueChart = null;
    }

    /*
     * Chart.js cannot display a meaningful
     * all-zero doughnut. Use one transparent
     * placeholder segment instead.
     */
    const hasData = total > 0;

    historyIssueChart = new Chart(canvas, {
        type: "doughnut",

        data: {
            labels: hasData ? labels : ["No events"],

            datasets: [
                {
                    data: hasData ? values : [1],

                    backgroundColor: hasData ? colors : ["#E8EEF6"],

                    borderColor: "#FFFFFF",

                    borderWidth: 4,

                    hoverBorderColor: "#FFFFFF",

                    hoverBorderWidth: 4,

                    hoverOffset: hasData ? 8 : 0,

                    spacing: 1,
                },
            ],
        },

        options: {
            responsive: true,

            maintainAspectRatio: false,

            cutout: "70%",

            animation: {
                duration: 750,

                easing: "easeOutQuart",
            },

            plugins: {
                legend: {
                    display: false,
                },

                tooltip: {
                    enabled: hasData,

                    backgroundColor: "#0F1F38",

                    titleColor: "#FFFFFF",

                    bodyColor: "#E8F0FC",

                    padding: 11,

                    cornerRadius: 10,

                    displayColors: true,

                    callbacks: {
                        label: function (context) {
                            const value = Number(context.raw || 0);

                            const percent = total > 0 ? (value / total) * 100 : 0;

                            return " " + context.label + ": " + value + " (" + percent.toFixed(1) + "%)";
                        },
                    },
                },
            },
        },
    });
}

/* =========================================================
   CUSTOM CHART LEGEND
   ========================================================= */

function renderChartLegend(issueCounts, total) {
    const host = document.getElementById("historyChartLegend");

    if (!host) {
        return;
    }

    host.innerHTML = "";

    chartIssueTypes.forEach(function (issueType) {
        const count = Number(issueCounts[issueType] || 0);

        const percent = total > 0 ? (count / total) * 100 : 0;

        const item = document.createElement("div");

        item.className = "insight-legend-item";

        item.innerHTML =
            "<span " +
            'class="insight-legend-color" ' +
            'style="background:' +
            escapeHtml(chartIssueColors[issueType]) +
            ';">' +
            "</span>" +
            "<span " +
            'class="insight-legend-label">' +
            escapeHtml(chartIssueLabels[issueType]) +
            "</span>" +
            "<span " +
            'class="insight-legend-count">' +
            count +
            "</span>" +
            "<span " +
            'class="insight-legend-percent">' +
            percent.toFixed(1) +
            "%" +
            "</span>";

        host.appendChild(item);
    });
}

/* =========================================================
   INSIGHTS FILTERS
   ========================================================= */

function clearInsightsFilters() {
    setInputValue("insightsFrom", "");

    setInputValue("insightsTo", "");

    setInputValue("insightsLab", "");

    setInputValue("insightsChannel", "");

    setInputValue("insightsIssue", "");

    loadHistoryInsights();
}

function copyRecordFiltersToInsights() {
    setInputValue("insightsFrom", getInputValue("historyFrom"));

    setInputValue("insightsTo", getInputValue("historyTo"));

    setInputValue("insightsLab", getInputValue("historyLab"));

    setInputValue("insightsChannel", getInputValue("historyChannel"));

    setInputValue("insightsIssue", getInputValue("historyIssue"));
}

function updateInsightsDescription() {
    const description = document.getElementById("insightsDescription");

    if (!description) {
        return;
    }

    const parts = [];

    const lab = getInputValue("insightsLab");

    const channel = getInputValue("insightsChannel");

    const issue = getInputValue("insightsIssue");

    const from = getInputValue("insightsFrom");

    const to = getInputValue("insightsTo");

    if (lab) {
        parts.push(lab);
    }

    if (channel) {
        parts.push("Channel " + channel.replace(/^CH-/i, ""));
    }

    if (issue) {
        parts.push(issue.replace(/_/g, " "));
    }

    if (from || to) {
        parts.push("selected date range");
    }

    description.textContent =
        parts.length > 0
            ? "Resolved incident distribution for " + parts.join(", ") + "."
            : "Distribution of all resolved historical incidents.";
}

/* =========================================================
   SMART OPERATIONS BRIEF
   Offline, deterministic and explainable analysis
   ========================================================= */

/**
 * Generates the Smart Operations Brief from the complete
 * active-issue dataset.
 *
 * This function does not use the active table filters.
 * It analyzes every active issue returned by the API,
 * matching the KPI and Channel Health behavior.
 */
async function generateOperationsBrief() {
    if (isOperationsBriefGenerating()) {
        return;
    }

    clearOperationsBriefError();
    showOperationsBriefLoading();
    setOperationsBriefButtonsBusy(true);

    try {
        /*
         * Keep factual counts, severity totals, lab concentration and
         * duration calculations deterministic in the browser.
         * Ollama is used only for the operational narrative.
         */
        const brief = analyzeOperationsData(issues);

        const response = await fetch(AI_API, {
            method: "POST",
            cache: "no-store",
            headers: {
                "Content-Type": "application/json",
                Accept: "application/json",
            },
            body: JSON.stringify({
                question: buildOperationsBriefQuestion(),
            }),
        });

        const data = await readJsonResponse(response);

        if (!response.ok) {
            throw new Error(data.error || "AI brief HTTP " + response.status);
        }

        if (!data.success) {
            throw new Error(data.error || "The local AI service could not generate the operations brief.");
        }

        const answer = safeText(data.answer).trim();

        if (!answer) {
            throw new Error("The local AI service returned an empty operations brief.");
        }

        applyAiNarrativeToBrief(brief, answer);
		latestOperationsBrief = brief;
		/*
		 * Full AI result now belongs in the modal.
		 */
		populateOperationsBriefModal(brief);
		/*
		 * Main dashboard remains compact.
		 */
		showCompactOperationsBriefState();
		/*
		 * Automatically show the newly generated result.
		 */
		openOperationsBriefModal();

    } catch (error) {
        console.error("Unable to generate operations brief", error);

        showOperationsBriefError(
            safeText(error && error.message) ||
                "Unable to generate the operations brief. Confirm that Ollama is running and try again."
        );
    } finally {
        setOperationsBriefButtonsBusy(false);
    }
}

/**
 * Gives Sniffer AI an exact output structure so the existing dashboard
 * cards can display each part without asking the model to calculate
 * counts that are already known by the browser.
 */
function buildOperationsBriefQuestion() {
    return (
        "Generate a concise Smart Operations Brief for the current monitoring context. " +
        "Use exactly these four headings on separate lines: " +
        "CURRENT SITUATION, PRIORITY OBSERVATIONS, RECOMMENDED CHECKS, OPERATIONAL FOCUS. " +
        "Under CURRENT SITUATION provide one short paragraph. " +
        "Under PRIORITY OBSERVATIONS provide up to four bullet points. " +
        "Under RECOMMENDED CHECKS provide up to four numbered steps. " +
        "Under OPERATIONAL FOCUS provide a short priority title followed by one short explanation. " +
        "Use only the supplied Sniffer Farm monitoring facts. " +
        "Do not invent causes, recoveries, timestamps or historical events. " +
        "If there are no active issues, state that no unresolved issues are provided and recommend confirming monitoring freshness."
    );
}

/**
 * Parses the structured Ollama answer and overlays the narrative onto
 * the deterministic brief. If a section is absent, the existing local
 * deterministic text remains as a safe fallback.
 */
function applyAiNarrativeToBrief(brief, answer) {
    const sections = parseOperationsBriefSections(answer);

    if (sections.currentSituation) {
        brief.situation = sections.currentSituation;
    }

    if (sections.priorityObservations.length > 0) {
        brief.observations = sections.priorityObservations;
    }

    if (sections.recommendedChecks.length > 0) {
        brief.recommendations = sections.recommendedChecks;
    }

    if (sections.operationalFocus) {
        const focus = parseOperationalFocus(sections.operationalFocus);
        brief.focusTitle = focus.title;
        brief.focusText = focus.text;
    }

    brief.aiAnswer = answer;
}

function parseOperationsBriefSections(answer) {
    const normalized = safeText(answer).replace(/\r/g, "").replace(/\*\*/g, "").trim();

    const sections = {
        currentSituation: "",
        priorityObservations: [],
        recommendedChecks: [],
        operationalFocus: "",
    };

    const headingPattern =
        /^(?:#{1,6}\s*)?(CURRENT SITUATION|PRIORITY OBSERVATIONS|RECOMMENDED CHECKS|OPERATIONAL FOCUS)\s*:?[ \t]*$/gim;

    const matches = [];
    let match;

    while ((match = headingPattern.exec(normalized)) !== null) {
        matches.push({
            heading: match[1].toUpperCase(),
            start: match.index,
            contentStart: headingPattern.lastIndex,
        });
    }

    if (matches.length === 0) {
        sections.currentSituation = normalized;
        return sections;
    }

    matches.forEach(function (item, index) {
        const contentEnd = index + 1 < matches.length ? matches[index + 1].start : normalized.length;
        const content = normalized.substring(item.contentStart, contentEnd).trim();

        if (item.heading === "CURRENT SITUATION") {
            sections.currentSituation = cleanAiParagraph(content);
        } else if (item.heading === "PRIORITY OBSERVATIONS") {
            sections.priorityObservations = parseAiList(content, 4);
        } else if (item.heading === "RECOMMENDED CHECKS") {
            sections.recommendedChecks = parseAiList(content, 4);
        } else if (item.heading === "OPERATIONAL FOCUS") {
            sections.operationalFocus = cleanAiParagraph(content);
        }
    });

    return sections;
}

function parseAiList(value, maximumItems) {
    const text = safeText(value).trim();

    if (!text) {
        return [];
    }

    let lines = text.split(/\n+/);

    if (lines.length === 1) {
        lines = text.split(/\s+(?=(?:[-*•]|\d+[.)])\s+)/);
    }

    return lines
        .map(function (line) {
            return cleanAiParagraph(line.replace(/^\s*(?:[-*•]|\d+[.)])\s*/, ""));
        })
        .filter(function (line) {
            return line.length > 0;
        })
        .slice(0, maximumItems);
}

function cleanAiParagraph(value) {
    return safeText(value)
        .replace(/^\s*(?:[-*•]|\d+[.)])\s*/, "")
        .replace(/\s+/g, " ")
        .trim();
}

function parseOperationalFocus(value) {
    const cleaned = cleanAiParagraph(value);

    if (!cleaned) {
        return {
            title: "Review current monitoring conditions",
            text: "Confirm the current dashboard findings against the source monitoring page.",
        };
    }

    const colonIndex = cleaned.indexOf(":");

    if (colonIndex > 0 && colonIndex < 80) {
        return {
            title: cleaned.substring(0, colonIndex).trim(),
            text: cleaned.substring(colonIndex + 1).trim(),
        };
    }

    const sentenceMatch = cleaned.match(/^(.{1,70}?[.!?])\s+(.+)$/);

    if (sentenceMatch) {
        return {
            title: sentenceMatch[1].replace(/[.!?]+$/, "").trim(),
            text: sentenceMatch[2].trim(),
        };
    }

    return {
        title: "Current operational priority",
        text: cleaned,
    };
}

function isOperationsBriefGenerating() {
    const button = document.getElementById("generateOperationsBriefBtn");
    return Boolean(button && button.disabled);
}

function setOperationsBriefButtonsBusy(busy) {
    setOperationsBriefButtonState("generateOperationsBriefBtn", busy, "Generating...", "Generate Brief");
    setOperationsBriefButtonState("refreshOperationsBriefBtn", busy, "Generating...", "Regenerate");
}

function setOperationsBriefButtonState(id, busy, busyText, normalText) {
    const button = document.getElementById(id);

    if (!button) {
        return;
    }

    button.disabled = busy;
    button.setAttribute("aria-busy", busy ? "true" : "false");

    if (id === "generateOperationsBriefBtn") {
        const label = button.querySelector("span:last-child");
        if (label) {
            label.textContent = busy ? busyText : normalText;
        }
    } else {
        button.textContent = busy ? busyText : normalText;
    }
}

function analyzeOperationsData(activeIssues) {
    const records = Array.isArray(activeIssues) ? activeIssues.slice() : [];

    const analysis = {
        activeCount: records.length,

        criticalCount: 0,

        warningCount: 0,

        infoCount: 0,

        mostAffectedLab: "N/A",

        mostAffectedLabCount: 0,

        mostAffectedBand: "N/A",

        mostAffectedBandCount: 0,

        topIssue: "NONE",

        topIssueCount: 0,

        longestIssue: null,

        longestDurationSeconds: 0,

        labCounts: {},

        bandCounts: {},

        issueCounts: {},

        observations: [],

        recommendations: [],

        situation: "",

        focusTitle: "",

        focusText: "",

        focusLevel: "healthy",
    };

    records.forEach(function (issue) {
        const issueType = getIssueType(issue);

        const severity = getEffectiveSeverity(issue, issueType);

        const lab = getLab(issue) || "UNKNOWN LAB";

        const band = safeText(issue.band) || "UNKNOWN BAND";

        const durationSeconds = getDurationSeconds(issue);

        incrementCount(analysis.issueCounts, issueType);

        incrementCount(analysis.labCounts, lab);

        incrementCount(analysis.bandCounts, lab + " • " + band);

        if (severity === "CRITICAL") {
            analysis.criticalCount++;
        } else if (severity === "WARNING") {
            analysis.warningCount++;
        } else {
            analysis.infoCount++;
        }

        if (durationSeconds > analysis.longestDurationSeconds) {
            analysis.longestDurationSeconds = durationSeconds;

            analysis.longestIssue = issue;
        }
    });

    const topLab = findHighestCount(analysis.labCounts);

    if (topLab) {
        analysis.mostAffectedLab = topLab.key;

        analysis.mostAffectedLabCount = topLab.count;
    }

    const topBand = findHighestCount(analysis.bandCounts);

    if (topBand) {
        analysis.mostAffectedBand = topBand.key;

        analysis.mostAffectedBandCount = topBand.count;
    }

    const topIssue = findHighestCount(analysis.issueCounts);

    if (topIssue) {
        analysis.topIssue = topIssue.key;

        analysis.topIssueCount = topIssue.count;
    }

    analysis.situation = buildCurrentSituation(analysis);

    analysis.observations = buildPriorityObservations(analysis);

    analysis.recommendations = buildOperationsRecommendations(analysis);

    const focus = buildOperationalFocus(analysis);

    analysis.focusTitle = focus.title;

    analysis.focusText = focus.text;

    analysis.focusLevel = focus.level;

    return analysis;
}

/* =========================================================
	EFFECTIVE SEVERITY
	========================================================= */

/**
 * Uses the API-provided severity first.
 *
 * The fallback reflects the current dashboard decision:
 * CONGESTED is CRITICAL.
 */
function getEffectiveSeverity(issue, issueType) {
    const suppliedSeverity = safeText(issue.severity).trim().toUpperCase();

    if (suppliedSeverity) {
        return suppliedSeverity;
    }

    if (issueType === "UNKNOWN_STATE" || issueType === "CHANNEL_MISSING" || issueType === "PAGE_DOWN") {
        return "CRITICAL";
    }

    if (issueType === "CONGESTED" || issueType === "STALE_UPDATE") {
        return "WARNING";
    }

    return "INFO";
}

/* =========================================================
	CURRENT SITUATION
	========================================================= */

function buildCurrentSituation(analysis) {
    if (analysis.activeCount === 0) {
        return (
            "No active operational issues are currently recorded. " +
            "The dashboard is showing a healthy active-state position. " +
            "Confirm that the monitoring cycle and source data are " +
            "continuing to update normally."
        );
    }

    const affectedLabCount = Object.keys(analysis.labCounts).length;

    let text =
        analysis.activeCount +
        " active issue" +
        pluralSuffix(analysis.activeCount) +
        " currently affect" +
        (analysis.activeCount === 1 ? "s" : "") +
        " " +
        affectedLabCount +
        " lab" +
        pluralSuffix(affectedLabCount) +
        ".";

    if (analysis.criticalCount > 0) {
        text +=
            " " +
            analysis.criticalCount +
            " issue" +
            pluralSuffix(analysis.criticalCount) +
            " " +
            (analysis.criticalCount === 1 ? "is" : "are") +
            " classified as critical.";
    }

    if (analysis.warningCount > 0) {
        text +=
            " " +
            analysis.warningCount +
            " warning" +
            pluralSuffix(analysis.warningCount) +
            " " +
            (analysis.warningCount === 1 ? "requires" : "require") +
            " operational review.";
    }

    if (analysis.mostAffectedLab !== "N/A") {
        text +=
            " " +
            analysis.mostAffectedLab +
            " is currently the most affected lab with " +
            analysis.mostAffectedLabCount +
            " active issue" +
            pluralSuffix(analysis.mostAffectedLabCount) +
            ".";
    }

    return text;
}

/* =========================================================
	PRIORITY OBSERVATIONS
	========================================================= */

function buildPriorityObservations(analysis) {
    const observations = [];

    if (analysis.activeCount === 0) {
        observations.push(
            "No congestion, stale updates, unknown states, " + "missing channels or page failures are currently active."
        );

        observations.push(
            "A healthy dashboard should still be confirmed against " +
                "the latest monitoring-cycle and source-page freshness."
        );

        return observations;
    }

    if (analysis.criticalCount > 0) {
        observations.push(
            analysis.criticalCount +
                " critical issue" +
                pluralSuffix(analysis.criticalCount) +
                " should be prioritized before warning-level conditions."
        );
    }

    const congestedCount = getCount(analysis.issueCounts, "CONGESTED");

    if (congestedCount > 0) {
        observations.push(
            congestedCount +
                " congested channel" +
                pluralSuffix(congestedCount) +
                " " +
                (congestedCount === 1 ? "is" : "are") +
                " currently reporting an active unhealthy state."
        );
    }

    const staleCount = getCount(analysis.issueCounts, "STALE_UPDATE");

    if (staleCount > 0) {
        observations.push(
            staleCount +
                " stale channel" +
                pluralSuffix(staleCount) +
                " " +
                (staleCount === 1 ? "has" : "have") +
                " exceeded the expected update-freshness threshold."
        );
    }

    const pageDownCount = getCount(analysis.issueCounts, "PAGE_DOWN");

    if (pageDownCount > 0) {
        observations.push(
            pageDownCount +
                " monitoring page" +
                pluralSuffix(pageDownCount) +
                " " +
                (pageDownCount === 1 ? "is" : "are") +
                " unavailable, affecting visibility for the related channels."
        );
    }

    const missingCount = getCount(analysis.issueCounts, "CHANNEL_MISSING");

    if (missingCount > 0) {
        observations.push(
            missingCount +
                " expected channel" +
                pluralSuffix(missingCount) +
                " " +
                (missingCount === 1 ? "is" : "are") +
                " absent from the current monitoring output."
        );
    }

    const unknownCount = getCount(analysis.issueCounts, "UNKNOWN_STATE");

    if (unknownCount > 0) {
        observations.push(
            unknownCount +
                " channel" +
                pluralSuffix(unknownCount) +
                " " +
                (unknownCount === 1 ? "has" : "have") +
                " an indeterminate operating state."
        );
    }

    if (analysis.mostAffectedLab !== "N/A" && analysis.mostAffectedLabCount > 1) {
        const labPercent = calculatePercentage(analysis.mostAffectedLabCount, analysis.activeCount);

        observations.push(
            analysis.mostAffectedLab + " accounts for " + labPercent.toFixed(0) + "% of the current active issues."
        );
    }

    if (analysis.longestIssue) {
        const longestType = getIssueType(analysis.longestIssue);

        observations.push(
            formatChannel(analysis.longestIssue.channel) +
                " in " +
                getLab(analysis.longestIssue) +
                " has the longest active condition at " +
                formatDuration(analysis.longestDurationSeconds) +
                " (" +
                longestType.replace(/_/g, " ") +
                ")."
        );
    }

    return limitList(observations, 6);
}

/* =========================================================
	RECOMMENDED CHECKS
	========================================================= */

function buildOperationsRecommendations(analysis) {
    const recommendations = [];

    if (analysis.activeCount === 0) {
        recommendations.push(
            "Confirm that the dashboard refresh timestamp continues " + "to update at the expected interval."
        );

        recommendations.push(
            "Verify the monitoring process and latest state.json " +
                "modified time before treating the environment as healthy."
        );

        recommendations.push("Continue routine observation for newly active conditions.");

        return recommendations;
    }

    if (getCount(analysis.issueCounts, "PAGE_DOWN") > 0) {
        recommendations.push(
            "Test the affected monitoring page URL from the Smart VDI " +
                "host and confirm network and HTTP availability."
        );
    }

    if (getCount(analysis.issueCounts, "CONGESTED") > 0) {
        recommendations.push(
            "Open the source page for each congested channel, confirm " +
                "the reported state, and review the affected frequency band."
        );
    }

    if (getCount(analysis.issueCounts, "CHANNEL_MISSING") > 0) {
        recommendations.push(
            "Compare the affected source page with the expected channel " +
                "baseline and confirm whether the channels are genuinely absent."
        );
    }

    if (getCount(analysis.issueCounts, "UNKNOWN_STATE") > 0) {
        recommendations.push(
            "Confirm that each unknown channel is present and verify " +
                "the exact state text displayed by the source page."
        );
    }

    if (getCount(analysis.issueCounts, "STALE_UPDATE") > 0) {
        recommendations.push(
            "Compare each stale channel Last Update value with the current " +
                "time and confirm whether several channels share the same page."
        );
    }

    if (analysis.longestIssue) {
        recommendations.push(
            "Prioritize " +
                formatChannel(analysis.longestIssue.channel) +
                " in " +
                getLab(analysis.longestIssue) +
                " because it has remained active for " +
                formatDuration(analysis.longestDurationSeconds) +
                "."
        );
    }

    recommendations.push(
        "Confirm the current findings against the source monitoring page " +
            "before raising or updating an operational incident."
    );

    return limitList(recommendations, 6);
}

/* =========================================================
	OPERATIONAL FOCUS
	========================================================= */

function buildOperationalFocus(analysis) {
    if (analysis.activeCount === 0) {
        return {
            title: "Healthy active state",

            text:
                "No unresolved issue is currently recorded. " +
                "The immediate focus is confirming monitoring freshness.",

            level: "healthy",
        };
    }

    if (getCount(analysis.issueCounts, "PAGE_DOWN") > 0) {
        return {
            title: "Restore monitoring visibility",

            text:
                "One or more monitoring pages are unavailable. " +
                "Page accessibility should be checked first because " +
                "channel-level status may be incomplete.",

            level: "critical",
        };
    }

    if (analysis.criticalCount > 0) {
        return {
            title: "Prioritize critical conditions",

            text:
                analysis.criticalCount +
                " critical issue" +
                pluralSuffix(analysis.criticalCount) +
                " require" +
                (analysis.criticalCount === 1 ? "s" : "") +
                " attention before warning-level freshness conditions.",

            level: "critical",
        };
    }

    if (getCount(analysis.issueCounts, "STALE_UPDATE") > 0) {
        return {
            title: "Validate update freshness",

            text:
                "Stale updates are the main active condition. " +
                "Review timestamp freshness and determine whether " +
                "the affected channels share a common source page.",

            level: "warning",
        };
    }

    return {
        title: "Review active monitoring conditions",

        text: "Use the source page and duration information to validate " + "the most persistent active conditions.",

        level: "attention",
    };
}

/* =========================================================
	BRIEF RENDERING
	========================================================= */

function renderOperationsBrief(brief) {
    hideElement("operationsBriefEmpty");

    hideElement("operationsBriefLoading");

    hideElement("operationsBriefError");

    //showElement("operationsBriefContent");

    setText("briefActiveCount", brief.activeCount);

    setText("briefCriticalCount", brief.criticalCount);

    setText("briefWarningCount", brief.warningCount);

    setText("briefMostAffectedLab", brief.mostAffectedLab);

    setText("briefLongestDuration", brief.longestIssue ? formatDuration(brief.longestDurationSeconds) : "N/A");

    setText("briefCurrentSituation", brief.situation);

    renderTextList("briefObservations", brief.observations);

    renderTextList("briefRecommendations", brief.recommendations);

    renderOperationalFocus(brief);
}

function renderTextList(elementId, items) {
    const element = document.getElementById(elementId);

    if (!element) {
        return;
    }

    element.innerHTML = "";

    if (!items || items.length === 0) {
        const emptyItem = document.createElement("li");

        emptyItem.textContent = "No observations generated.";

        element.appendChild(emptyItem);

        return;
    }

    items.forEach(function (itemText) {
        const item = document.createElement("li");

        item.textContent = itemText;

        element.appendChild(item);
    });
}

function renderOperationalFocus(brief) {
    const host = document.getElementById("briefOperationalFocus");

    if (!host) {
        return;
    }

    host.innerHTML = "";

    const status = document.createElement("span");

    status.className = "brief-focus-status " + getFocusLevelClass(brief.focusLevel);

    status.textContent = brief.focusTitle;

    const text = document.createElement("p");

    text.textContent = brief.focusText;

    host.appendChild(status);

    host.appendChild(text);
}

function getFocusLevelClass(level) {
    if (level === "critical") {
        return "brief-focus-critical";
    }

    if (level === "warning") {
        return "brief-focus-warning";
    }

    if (level === "healthy") {
        return "brief-focus-healthy";
    }

    return "brief-focus-attention";
}

/* =========================================================
	BRIEF DISPLAY STATES
	========================================================= */

function showOperationsBriefLoading() {
    hideElement("operationsBriefEmpty");

    hideElement("operationsBriefContent");

    hideElement("operationsBriefError");

    showElement("operationsBriefLoading");
}

function showOperationsBriefError(message) {
    hideElement("operationsBriefLoading");

    hideElement("operationsBriefContent");

    showElement("operationsBriefEmpty");

    const errorBox = document.getElementById("operationsBriefError");

    if (errorBox) {
        errorBox.textContent = message;

        errorBox.classList.remove("hidden");
    }
}

function clearOperationsBriefError() {
    const errorBox = document.getElementById("operationsBriefError");

    if (!errorBox) {
        return;
    }

    errorBox.textContent = "";

    errorBox.classList.add("hidden");
}

function setOperationsBriefGeneratedTime() {
    setText("operationsBriefGeneratedTime", "Generated " + formatCurrentTime());
}

/* =========================================================
	COPY OPERATIONS BRIEF
	========================================================= */

function copyOperationsBrief() {
    if (!latestOperationsBrief) {
        showOperationsBriefError("Generate the operations brief before copying it.");

        return;
    }

    const text = buildOperationsBriefPlainText(latestOperationsBrief);

    /*
     * navigator.clipboard normally requires HTTPS
     * or localhost. The dashboard currently runs
     * over internal HTTP, so provide a reliable
     * textarea fallback.
     */
    if (navigator.clipboard && window.isSecureContext) {
        navigator.clipboard
            .writeText(text)
            .then(function () {
                showCopySuccess();
            })
            .catch(function () {
                copyTextUsingFallback(text);
            });
    } else {
        copyTextUsingFallback(text);
    }
}

function copyTextUsingFallback(text) {
    const textarea = document.createElement("textarea");

    textarea.value = text;

    textarea.setAttribute("readonly", "readonly");

    textarea.style.position = "fixed";

    textarea.style.left = "-9999px";

    textarea.style.top = "0";

    document.body.appendChild(textarea);

    textarea.select();

    try {
        const successful = document.execCommand("copy");

        if (!successful) {
            throw new Error("Copy command was unsuccessful");
        }

        showCopySuccess();
    } catch (error) {
        console.error("Unable to copy operations brief", error);

        showOperationsBriefError(
            "Unable to copy the brief automatically. " + "Please select and copy the text manually."
        );
    } finally {
        document.body.removeChild(textarea);
    }
}

function showCopySuccess() {
    const button = document.getElementById("copyOperationsBriefBtn");

    if (!button) {
        return;
    }

    const originalText = button.textContent;

    button.textContent = "Copied";

    window.setTimeout(function () {
        button.textContent = originalText;
    }, 1400);
}

/* =========================================================
	PLAIN-TEXT BRIEF
	========================================================= */

function buildOperationsBriefPlainText(brief) {
    const lines = [];

    lines.push("SMART OPERATIONS BRIEF");

    lines.push("Generated: " + formatCurrentTime());

    lines.push("");

    lines.push("CURRENT SITUATION");

    lines.push(brief.situation);

    lines.push("");

    lines.push("SUMMARY");

    lines.push("Active Issues: " + brief.activeCount);

    lines.push("Critical: " + brief.criticalCount);

    lines.push("Warnings: " + brief.warningCount);

    lines.push("Most Affected Lab: " + brief.mostAffectedLab);

    lines.push("Longest Active: " + (brief.longestIssue ? formatDuration(brief.longestDurationSeconds) : "N/A"));

    lines.push("");

    lines.push("PRIORITY OBSERVATIONS");

    brief.observations.forEach(function (observation) {
        lines.push("- " + observation);
    });

    lines.push("");

    lines.push("RECOMMENDED CHECKS");

    brief.recommendations.forEach(function (recommendation, index) {
        lines.push(index + 1 + ". " + recommendation);
    });

    lines.push("");

    lines.push("OPERATIONAL FOCUS");

    lines.push(brief.focusTitle + ": " + brief.focusText);

    lines.push("");

    lines.push(
        "Advisory analysis generated from current dashboard data. " +
            "Confirm findings against the source monitoring page."
    );

    return lines.join("\n");
}

/* =========================================================
	ANALYSIS HELPERS
	========================================================= */

function incrementCount(counts, key) {
    const safeKey = key || "UNKNOWN";

    if (!counts[safeKey]) {
        counts[safeKey] = 0;
    }

    counts[safeKey]++;
}

function getCount(counts, key) {
    return Number(counts[key] || 0);
}

function findHighestCount(counts) {
    const keys = Object.keys(counts);

    if (keys.length === 0) {
        return null;
    }

    let highestKey = keys[0];

    let highestCount = Number(counts[highestKey] || 0);

    keys.forEach(function (key) {
        const count = Number(counts[key] || 0);

        if (count > highestCount) {
            highestKey = key;

            highestCount = count;
        }
    });

    return {
        key: highestKey,

        count: highestCount,
    };
}

function calculatePercentage(value, total) {
    if (!total || total <= 0) {
        return 0;
    }

    return (Number(value) / Number(total)) * 100;
}

function pluralSuffix(count) {
    return Number(count) === 1 ? "" : "s";
}

function limitList(values, maximum) {
    if (!Array.isArray(values)) {
        return [];
    }

    return values.slice(0, maximum);
}

const viewOperationsBriefButton = document.getElementById("viewOperationsBriefBtn");

if (viewOperationsBriefButton) {
    viewOperationsBriefButton.addEventListener("click", function () {
        if (!latestOperationsBrief) {
            return;
        }

        populateOperationsBriefModal(latestOperationsBrief);

        openOperationsBriefModal();
    });
}

const compactRegenerateBriefButton =
    document.getElementById(
        "compactRegenerateBriefBtn"
    );

if (compactRegenerateBriefButton) {

    compactRegenerateBriefButton.addEventListener(
        "click",
        function () {

            hideElement(
                "operationsBriefCompact"
            );

            generateOperationsBrief();
        }
    );
}

/* =========================================================
   EVENT LISTENERS
   ========================================================= */

function initializeDashboardEvents() {
    addClickListener("refreshBtn", function () {
        loadIssues();

        loadHistoryCount();

        if (isHistoryModalOpen()) {
            if (currentHistoryView === "insights") {
                loadHistoryInsights();
            } else {
                loadHistory();
            }
        }
    });

    addClickListener("generateOperationsBriefBtn", generateOperationsBrief);

    addClickListener("refreshOperationsBriefBtn", generateOperationsBrief);

    addClickListener("copyOperationsBriefBtn", copyOperationsBrief);

    addClickListener("openHistoryBtn", openHistoryModal);

    addClickListener("closeHistoryBtn", closeHistoryModal);

    addClickListener("historyModalBackdrop", closeHistoryModal);

    addClickListener("historyRecordsTab", showHistoryRecordsView);

    addClickListener("historyInsightsTab", showHistoryInsightsView);

    addClickListener("searchHistoryBtn", searchHistory);

    addClickListener("clearHistoryBtn", clearHistoryFilters);

    addClickListener("exportCsvBtn", exportHistoryCsv);

    addClickListener("exportPdfBtn", exportHistoryPdf);

    addClickListener("historyPreviousBtn", previousHistoryPage);

    addClickListener("historyNextBtn", nextHistoryPage);

    addClickListener("generateInsightsBtn", loadHistoryInsights);

    addClickListener("clearInsightsBtn", clearInsightsFilters);

    document.addEventListener("keydown", function (event) {
        if (event.key === "Escape") {
            closeHistoryModal();
        }
    });
}

/* =========================================================
   FIELD HELPERS
   ========================================================= */

function getIssueType(issue) {
    return normalizeIssueType(issue.status || issue.alertType || issue.issue || issue.type);
}

function normalizeIssueType(value) {
    return safeText(value).trim().toUpperCase().replace(/\s+/g, "_");
}

function getLab(issue) {
    return safeText(issue.lab || issue.labName);
}

function getDurationSeconds(issue) {
    const storedDuration = Number(issue.durationSeconds);

    if (!isNaN(storedDuration) && storedDuration >= 0) {
        return storedDuration;
    }

    const firstDetected = parseDateTime(issue.firstDetected);

    if (!firstDetected) {
        return 0;
    }

    const end = new Date();

    const milliseconds = end.getTime() - firstDetected.getTime();

    return milliseconds > 0 ? Math.floor(milliseconds / 1000) : 0;
}

function getSeverityClass(severity) {
    const normalized = safeText(severity).toUpperCase();

    if (normalized === "CRITICAL") {
        return "severity-critical";
    }

    if (normalized === "WARNING") {
        return "severity-warning";
    }

    return "severity-info";
}

function getShortIssueLabel(issueType) {
    if (issueType === "STALE_UPDATE") {
        return "STALE";
    }

    if (issueType === "UNKNOWN_STATE") {
        return "UNKNOWN";
    }

    if (issueType === "CHANNEL_MISSING") {
        return "MISSING";
    }

    if (issueType === "PAGE_DOWN") {
        return "PAGE DOWN";
    }

    return issueType.replace(/_/g, " ");
}

/* =========================================================
   DATE / TIME FORMATTING
   ========================================================= */

function formatDateTime(value) {
    if (!value) {
        return "N/A";
    }

    const date = parseDateTime(value);

    if (!date) {
        return escapeHtml(value);
    }

    const day = padNumber(date.getDate());

    const months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

    const month = months[date.getMonth()];

    const year = date.getFullYear();

    const hour = padNumber(date.getHours());

    const minute = padNumber(date.getMinutes());

    return day + "-" + month + "-" + year + " " + hour + ":" + minute;
}

function parseDateTime(value) {
    if (!value) {
        return null;
    }

    if (value instanceof Date) {
        return isNaN(value.getTime()) ? null : value;
    }

    const cleanValue = String(value).trim();

    /*
     * Backend format:
     * yyyy-MM-dd HH:mm:ss
     *
     * Replace the space with T for more reliable
     * parsing in Edge and Chrome.
     */
    const normalized = cleanValue.indexOf("T") >= 0 ? cleanValue : cleanValue.replace(" ", "T");

    const date = new Date(normalized);

    return isNaN(date.getTime()) ? null : date;
}

function formatCurrentTime() {
    const now = new Date();

    return (
        padNumber(now.getDate()) +
        "-" +
        ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"][now.getMonth()] +
        "-" +
        now.getFullYear() +
        " " +
        padNumber(now.getHours()) +
        ":" +
        padNumber(now.getMinutes())
    );
}

/* =========================================================
   DURATION FORMATTING
   ========================================================= */

function formatDuration(value) {
    const totalSeconds = Math.max(0, Number(value) || 0);

    if (totalSeconds < 60) {
        return totalSeconds + "s";
    }

    const totalMinutes = Math.floor(totalSeconds / 60);

    if (totalMinutes < 60) {
        return totalMinutes + "m";
    }

    const hours = Math.floor(totalMinutes / 60);

    const minutes = totalMinutes % 60;

    if (hours < 24) {
        return minutes > 0 ? hours + "h " + minutes + "m" : hours + "h";
    }

    const days = Math.floor(hours / 24);

    const remainingHours = hours % 24;

    return remainingHours > 0 ? days + "d " + remainingHours + "h" : days + "d";
}

/* =========================================================
   GENERIC DOM HELPERS
   ========================================================= */

function setText(id, value) {
    const element = document.getElementById(id);

    if (element) {
        element.textContent = value;
    }
}

function getInputValue(id) {
    const element = document.getElementById(id);

    return element ? element.value.trim() : "";
}

function setInputValue(id, value) {
    const element = document.getElementById(id);

    if (element) {
        element.value = value;
    }
}

function appendParameter(parameters, name, value) {
    if (value) {
        parameters.set(name, value);
    }
}

function addClickListener(id, handler) {
    const element = document.getElementById(id);

    if (element) {
        element.addEventListener("click", handler);
    }
}

function showElement(id) {
    const element = document.getElementById(id);

    if (element) {
        element.classList.remove("hidden");
    }
}

function hideElement(id) {
    const element = document.getElementById(id);

    if (element) {
        element.classList.add("hidden");
    }
}

function isHistoryModalOpen() {
    const modal = document.getElementById("historyModal");

    return modal && !modal.classList.contains("hidden");
}

/* =========================================================
   ERROR HELPERS
   ========================================================= */

function showMainError(message) {
    const banner = document.getElementById("errorBanner");

    if (!banner) {
        return;
    }

    banner.textContent = message;

    banner.classList.remove("hidden");
}

function clearMainError() {
    const banner = document.getElementById("errorBanner");

    if (!banner) {
        return;
    }

    banner.textContent = "";

    banner.classList.add("hidden");
}

function showErrorBox(errorBox, message) {
    if (!errorBox) {
        return;
    }

    errorBox.textContent = message || "Unknown error";

    errorBox.classList.remove("hidden");
}

function hideErrorBox(errorBox) {
    if (!errorBox) {
        return;
    }

    errorBox.textContent = "";

    errorBox.classList.add("hidden");
}

/* =========================================================
   SAFE VALUE HELPERS
   ========================================================= */

function safeText(value) {
    if (value === null || value === undefined) {
        return "";
    }

    return String(value);
}

function escapeHtml(value) {
    return safeText(value)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}

function formatChannel(value) {
    const channel = safeText(value).trim();

    if (!channel || channel.toUpperCase() === "N/A") {
        return "N/A";
    }

    if (channel.toUpperCase().indexOf("CH-") === 0) {
        return channel.toUpperCase();
    }

    return "CH-" + channel;
}

function padNumber(value) {
    return value < 10 ? "0" + value : String(value);
}

function compareChannels(left, right) {
    const leftChannel = parseInt(left.channel, 10);

    const rightChannel = parseInt(right.channel, 10);

    if (isNaN(leftChannel) && isNaN(rightChannel)) {
        return 0;
    }

    if (isNaN(leftChannel)) {
        return 1;
    }

    if (isNaN(rightChannel)) {
        return -1;
    }

    return leftChannel - rightChannel;
}

async function readJsonResponse(response) {
    const text = await response.text();

    if (!text) {
        return {};
    }

    try {
        return JSON.parse(text);
    } catch (error) {
        throw new Error("Server returned an invalid JSON response");
    }
}

/* =========================================================
   INITIALIZATION
   ========================================================= */

function initializeDashboard() {
    initializeDashboardEvents();

    renderIssueFilters();

    renderDurationFilters();

    loadIssues();

    loadHistoryCount();

    setInterval(function () {
        loadIssues();

        loadHistoryCount();
    }, REFRESH_MS);
}

function buildHistoryExportUrl(format) {
    const params = new URLSearchParams();

    params.set("format", format);

    /*
     * Export uses EXACTLY the same filters
     * currently selected on the Records tab.
     */

    appendParameter(params, "from", getInputValue("historyFrom"));

    appendParameter(params, "to", getInputValue("historyTo"));

    appendParameter(params, "lab", getInputValue("historyLab"));

    appendParameter(params, "channel", getInputValue("historyChannel"));

    appendParameter(params, "issue", getInputValue("historyIssue"));

    return HISTORY_EXPORT_API + "?" + params.toString();
}

function exportHistoryCsv() {
    /*
     * Browser starts a normal file download.
     *
     * Export servlet returns:
     *
     * Content-Disposition:
     * attachment; filename="sniffer-history-....csv"
     */
    window.location.href = buildHistoryExportUrl("csv");
}

function exportHistoryPdf() {
    /*
     * Browser starts a normal file download.
     *
     * Export servlet returns:
     *
     * Content-Disposition:
     * attachment; filename="sniffer-history-....pdf"
     */
    window.location.href = buildHistoryExportUrl("pdf");
}

if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", initializeDashboard);
} else {
    initializeDashboard();
}

/* =========================================================
   SMART OPERATIONS BRIEF MODAL
   ========================================================= */

/**
 * Populates the Smart Operations Brief modal using the
 * already generated deterministic + AI brief.
 *
 * No additional Ollama request is made here.
 */
function populateOperationsBriefModal(brief) {
    if (!brief) {
        return;
    }

    setText("modalBriefActiveCount", brief.activeCount);

    setText("modalBriefCriticalCount", brief.criticalCount);

    setText("modalBriefWarningCount", brief.warningCount);

    setText("modalBriefMostAffectedLab", brief.mostAffectedLab || "N/A");

    setText("modalBriefLongestDuration", brief.longestIssue ? formatDuration(brief.longestDurationSeconds) : "N/A");

    setText("modalBriefCurrentSituation", brief.situation || "No current situation was provided.");

    renderTextList("modalBriefObservations", brief.observations);

    renderTextList("modalBriefRecommendations", brief.recommendations);

    renderModalOperationalFocus(brief);

    setText("modalBriefGeneratedTime", formatCurrentTime());
}

/**
 * Renders the operational-focus title and description
 * in the modal.
 */
function renderModalOperationalFocus(brief) {
    const container = document.getElementById("modalBriefOperationalFocus");

    if (!container) {
        return;
    }

    container.innerHTML = "";

    const title = document.createElement("strong");

    title.textContent = safeText(brief.focusTitle).trim() || "Current operational priority";

    const description = document.createElement("p");

    description.textContent =
        safeText(brief.focusText).trim() ||
        "Confirm the current dashboard findings " + "against the source monitoring page.";

    container.appendChild(title);
    container.appendChild(description);
}

/**
 * Opens the operations brief modal.
 */
function openOperationsBriefModal() {
    const modal = document.getElementById("operationsBriefModal");

    if (!modal) {
        return;
    }

    /*
     * If the brief was already generated, populate the
     * modal again before showing it.
     */
    if (latestOperationsBrief) {
        populateOperationsBriefModal(latestOperationsBrief);
    }

    modal.classList.remove("hidden");

    document.body.classList.add("operations-brief-modal-open");

    /*
     * Move keyboard focus to the close button.
     */
    window.setTimeout(function () {
        const closeButton = document.getElementById("closeOperationsBriefModalBtn");

        if (closeButton) {
            closeButton.focus();
        }
    }, 0);
}

/**
 * Closes the operations brief modal.
 */
function closeOperationsBriefModal() {
    const modal = document.getElementById("operationsBriefModal");
    if (!modal) {
        return;
    }
    modal.classList.add("hidden");
    document.body.classList.remove("operations-brief-modal-open");
    /*
     * Keep the generated result in memory.
     * Only collapse the dashboard presentation.
     */
    if (latestOperationsBrief) {
        showCompactOperationsBriefState();
    }
    const viewButton = document.getElementById("viewOperationsBriefBtn");
    if (viewButton) {
        viewButton.focus();
    }
}


/**
 * Returns true when the modal is currently visible.
 */
function isOperationsBriefModalOpen() {
    const modal = document.getElementById("operationsBriefModal");

    return Boolean(modal && !modal.classList.contains("hidden"));
}

/**
 * Copies the latest Smart Operations Brief.
 *
 * This reuses the existing deterministic + AI brief object.
 */
function copyModalOperationsBrief() {
    if (!latestOperationsBrief) {
        showOperationsBriefError("Generate the Smart Operations Brief before copying it.");

        return;
    }

    const text = buildOperationsBriefPlainText(latestOperationsBrief);

    copyTextToClipboard(text)
        .then(function () {
            showTemporaryModalButtonText("modalCopyBriefBtn", "Copied", "Copy Brief");
        })
        .catch(function (error) {
            console.error("Unable to copy operations brief", error);

            showOperationsBriefError("Unable to copy the operations brief.");
        });
}

/**
 * Regenerates the AI brief from the modal.
 *
 * The modal is closed while the request is running so that
 * the dashboard's existing loading state remains visible.
 * It reopens automatically when generation succeeds.
 */
function regenerateOperationsBriefFromModal() {
    closeOperationsBriefModal();

    generateOperationsBrief();
}

/**
 * Temporarily changes a modal button label.
 */
function showTemporaryModalButtonText(buttonId, temporaryText, originalText) {
    const button = document.getElementById(buttonId);

    if (!button) {
        return;
    }

    button.textContent = temporaryText;

    window.setTimeout(function () {
        button.textContent = originalText;
    }, 1600);
}

/**
 * Copies text using the Clipboard API where available.
 *
 * The textarea fallback supports older internal browsers
 * that may not expose navigator.clipboard.
 */
function copyTextToClipboard(text) {
    if (navigator.clipboard && typeof navigator.clipboard.writeText === "function") {
        return navigator.clipboard.writeText(text);
    }

    return new Promise(function (resolve, reject) {
        const textarea = document.createElement("textarea");

        textarea.value = safeText(text);

        textarea.setAttribute("readonly", "readonly");

        textarea.style.position = "fixed";

        textarea.style.left = "-9999px";

        textarea.style.top = "0";

        document.body.appendChild(textarea);

        textarea.select();

        try {
            const copied = document.execCommand("copy");

            document.body.removeChild(textarea);

            if (copied) {
                resolve();
            } else {
                reject(new Error("The browser rejected the copy operation."));
            }
        } catch (error) {
            document.body.removeChild(textarea);

            reject(error);
        }
    });
}

/* =========================================================
   MODAL EVENT HANDLERS
   ========================================================= */

/*
 * X button.
 */
const operationsBriefModalCloseButton = document.getElementById("closeOperationsBriefModalBtn");

if (operationsBriefModalCloseButton) {
    operationsBriefModalCloseButton.addEventListener("click", closeOperationsBriefModal);
}

/*
 * Footer Close button.
 */
const operationsBriefModalFooterCloseButton = document.getElementById("modalCloseBriefBtn");

if (operationsBriefModalFooterCloseButton) {
    operationsBriefModalFooterCloseButton.addEventListener("click", closeOperationsBriefModal);
}

/*
 * Backdrop click.
 */
const operationsBriefModalBackdrop = document.getElementById("operationsBriefModalBackdrop");

if (operationsBriefModalBackdrop) {
    operationsBriefModalBackdrop.addEventListener("click", closeOperationsBriefModal);
}

/*
 * Modal Copy Brief button.
 */
const operationsBriefModalCopyButton = document.getElementById("modalCopyBriefBtn");

if (operationsBriefModalCopyButton) {
    operationsBriefModalCopyButton.addEventListener("click", copyModalOperationsBrief);
}

/*
 * Modal Regenerate button.
 */
const operationsBriefModalRegenerateButton = document.getElementById("modalRegenerateBriefBtn");

if (operationsBriefModalRegenerateButton) {
    operationsBriefModalRegenerateButton.addEventListener("click", regenerateOperationsBriefFromModal);
}

/*
 * Escape key closes the modal.
 */
document.addEventListener("keydown", function (event) {
    if (event.key === "Escape" && isOperationsBriefModalOpen()) {
        closeOperationsBriefModal();
    }
});

function showCompactOperationsBriefState() {
    hideElement("operationsBriefEmpty");
    hideElement("operationsBriefLoading");
    hideElement("operationsBriefError");

    showElement("operationsBriefCompact");

    setText("compactBriefGeneratedTime", "Generated: " + formatCurrentTime());
}

function showInitialOperationsBriefState() {
    hideElement("operationsBriefLoading");
    hideElement("operationsBriefCompact");
    hideElement("operationsBriefError");

    showElement("operationsBriefEmpty");
}