package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.entity.Fund;
import com.gsips.gsips_api.entity.FundNavHistory;
import com.gsips.gsips_api.repository.FundRepository;
import com.gsips.gsips_api.repository.FundNavHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Fetches NAV data from AMFI India.
 *
 * BULK — portal.amfiindia.com/spages/NAVAll.txt
 *   Used by nightly scheduler at 11 PM.
 *   One HTTP call updates ALL funds.
 *   Uses 4 parallel threads for DB writes.
 *
 *   Column layout:
 *   [0] SchemeCode
 *   [1] ISIN Div Payout
 *   [2] ISIN Growth
 *   [3] SchemeName
 *   [4] NAV
 *   [5] Repurchase (sometimes empty)
 *   [6] Sale Price (sometimes empty)
 *   [7] Date  ← BUT some funds have fewer columns
 *
 *   DATE RULE: date is always the LAST non-empty column.
 *   Never use fixed index 7 — some funds have only 5 columns.
 *   Search from the end of parts[] for the date.
 *
 * After nightly update ALL consumers read from DB:
 *   - SipNavLogServiceImpl  → fund.getCurrentNav()
 *   - SipGoalServiceImpl    → fund.getCurrentNav()
 *   - PortfolioServiceImpl  → fund.getCurrentNav()
 *   - SipServiceImpl (auto instalment) → via SipNavLogServiceImpl → DB
 *
 * No AMFI API calls during user requests.
 */
@Service
public class AmfiNavService {

    private static final Logger log =
            Logger.getLogger(AmfiNavService.class.getName());

    private static final String AMFI_BULK_URL =
            "https://portal.amfiindia.com/spages/NAVAll.txt";

    private static final String AMFI_HISTORY_URL =
            "https://portal.amfiindia.com/DownloadNAVHistoryReport_Po.aspx";

    private static final DateTimeFormatter AMFI_DATE_FMT =
            DateTimeFormatter.ofPattern("dd-MMM-yyyy");

    @Autowired private FundRepository          fundRepo;
    @Autowired private FundNavHistoryRepository navHistoryRepo;

    // ═══════════════════════════════════════════════════════════════════════
    // BULK UPDATE — called by SipScheduler at 11 PM
    // ═══════════════════════════════════════════════════════════════════════

    public Map<String, Integer> fetchAndUpdateAllFunds() {
        int updated  = 0;
        int notFound = 0;
        int failed   = 0;

        try {
            log.info("Downloading NAVAll.txt from " + AMFI_BULK_URL);

            List<Fund> activeFunds =
                    fundRepo.findByIsActiveTrueAndAmfiSchemeCodeIsNotNull();

            if (activeFunds.isEmpty()) {
                log.info("No active funds with AMFI scheme codes.");
                return buildResult(0, 0, 0);
            }

            // Build lookup: schemeCode → Fund for O(1) matching
            Map<String, Fund> fundByCode = new HashMap<>();
            for (Fund fund : activeFunds) {
                fundByCode.put(fund.getAmfiSchemeCode().trim(), fund);
            }

            log.info("Looking for NAV of " + activeFunds.size() + " fund(s)...");

            String[] lines = downloadBulkFile();
            log.info("Downloaded " + lines.length + " lines from AMFI.");

            LocalDateTime fetchedAt = LocalDateTime.now();

            // 4 parallel threads for DB writes — much faster
            ExecutorService executor = Executors.newFixedThreadPool(4);

            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty()) continue;
                if (line.startsWith("Scheme Code")) continue;
                if (!line.contains(";")) continue;

                String[] parts = line.split(";", -1);
                if (parts.length < 5) continue;

                // Only data lines — first column must be numeric scheme code
                String schemeCode = parts[0].trim();
                if (!schemeCode.matches("\\d+")) continue;

                // NAV is always at index 4
                String navStr = parts[4].trim();
                if (navStr.isEmpty() || navStr.equals("N.A.") ||
                        navStr.equals("0")) continue;

                // DATE — always the LAST non-empty column
                // Some funds have 5 cols, some 8 — date is always last
                String dateStr = extractLastNonEmpty(parts);
                if (dateStr.isEmpty()) {
                    log.warning("No date in AMFI line for schemeCode: " +
                                schemeCode);
                    continue;
                }

                // Check if this fund is in our catalogue
                Fund fund = fundByCode.get(schemeCode);
                if (fund == null) continue;

                // Parse NAV
                BigDecimal navValue;
                try {
                    navValue = new BigDecimal(navStr);
                } catch (NumberFormatException e) {
                    continue;
                }

                // Parse date — use AMFI date directly, never today
                LocalDate navDate = parseBulkDate(dateStr);
                if (navDate == null) {
                    log.warning("Cannot parse date [" + dateStr + "] for " +
                                fund.getAmfiSchemeName() + " — skipping");
                    continue;
                }

                // DB write in parallel thread
                final Fund      f  = fund;
                final BigDecimal n = navValue;
                final LocalDate  d = navDate;
                final LocalDateTime fa = fetchedAt;

                executor.submit(() -> {
                    try {
                        fundRepo.updateNavSuccess(f.getId(), n, d, fa);
                        // Insert into nav_history — enables daily/monthly gain calculations
                        if (!navHistoryRepo.existsByFundIdAndNavDate(f.getId(), d)) {
                            navHistoryRepo.save(new FundNavHistory(f.getId(), d, n));
                        }
                        log.info("✅ " + f.getAmfiSchemeName() +
                                 " → " + n + " (NAV date: " + d + ")");
                    } catch (Exception e) {
                        log.warning("❌ DB failed for " +
                                    f.getAmfiSchemeName() +
                                    ": " + e.getMessage());
                        fundRepo.updateNavFailure(f.getId(), fa,
                                "DB failed: " + e.getMessage());
                    }
                });

                fundByCode.remove(schemeCode);
                updated++;
            }

            // Wait for all DB writes to finish
            executor.shutdown();
            executor.awaitTermination(60, TimeUnit.SECONDS);

            // Remaining funds were not in the AMFI file
            for (Fund nf : fundByCode.values()) {
                notFound++;
                log.warning("⚠ Not in AMFI file: " +
                            nf.getAmfiSchemeName() +
                            " (code: " + nf.getAmfiSchemeCode() + ")");
                fundRepo.updateNavFailure(nf.getId(), fetchedAt,
                        "Not found in NAVAll.txt");
            }

        } catch (Exception e) {
            log.severe("Bulk fetch FAILED: " + e.getMessage());
            List<Fund> all =
                    fundRepo.findByIsActiveTrueAndAmfiSchemeCodeIsNotNull();
            LocalDateTime now = LocalDateTime.now();
            for (Fund f : all) {
                failed++;
                fundRepo.updateNavFailure(f.getId(), now,
                        "Bulk fetch failed: " + e.getMessage());
            }
        }

        return buildResult(updated, notFound, failed);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // SINGLE FUND — only used by trigger-nav-update for one fund if needed
    // Normal flow: all consumers read from DB after nightly update
    // ═══════════════════════════════════════════════════════════════════════

    public BigDecimal fetchSingleFundNav(Fund fund) {
        if (fund.getAmfiSchemeCode() == null)
            throw new RuntimeException(
                    "No AMFI code: " + fund.getAmfiSchemeName());

        BigDecimal nav     = null;
        LocalDate  navDate = null;

        // Try today → yesterday → day before (holiday handling)
        for (int daysBack = 0; daysBack <= 2; daysBack++) {
            LocalDate date = LocalDate.now().minusDays(daysBack);
            nav = fetchNavForDate(fund.getAmfiSchemeCode(), date);
            if (nav != null) {
                navDate = date; // store actual business date
                break;
            }
        }

        if (nav == null)
            throw new RuntimeException(
                    "NAV not available for " + fund.getAmfiSchemeName() +
                    " — no data for last 3 days.");

        fundRepo.updateNavSuccess(
                fund.getId(), nav, navDate, LocalDateTime.now());

        // Also insert into nav_history for daily/monthly gain calculations
        if (navDate != null &&
                !navHistoryRepo.existsByFundIdAndNavDate(fund.getId(), navDate)) {
            navHistoryRepo.save(new FundNavHistory(fund.getId(), navDate, nav));
        }

        log.info("Single NAV fetched: " + fund.getAmfiSchemeName() +
                 " → " + nav + " (date: " + navDate + ")");
        return nav;
    }

    public BigDecimal fetchSingleFundNav(UUID fundId) {
        Fund fund = fundRepo.findById(fundId)
                .orElseThrow(() -> new RuntimeException(
                        "Fund not found: " + fundId));
        return fetchSingleFundNav(fund);
    }

    /**
     * Returns NAV from DB — no AMFI call.
     * All goal/portfolio/instalment consumers use this.
     */
    public BigDecimal getNavFromDb(UUID fundId) {
        Fund fund = fundRepo.findById(fundId)
                .orElseThrow(() -> new RuntimeException(
                        "Fund not found: " + fundId));
        if (fund.getCurrentNav() == null)
            throw new RuntimeException(
                    "No NAV for: " + fund.getAmfiSchemeName() +
                    ". Run POST /api/funds/trigger-nav-update first.");
        return fund.getCurrentNav();
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PRIVATE HELPERS
    // ═══════════════════════════════════════════════════════════════════════

    private BigDecimal fetchNavForDate(String schemeCode, LocalDate date) {
        try {
            String dateStr = date.format(AMFI_DATE_FMT); // "29-May-2026"
            String urlStr  = AMFI_HISTORY_URL +
                             "?frmdt=" + dateStr +
                             "&todt="  + dateStr +
                             "&tp=1";

            HttpURLConnection conn =
                    (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(12000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");

            if (conn.getResponseCode() != 200) return null;

            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = line.split(";", -1);
                    if (parts.length >= 5 &&
                            parts[0].trim().equals(schemeCode)) {
                        String navStr = parts[4].trim();
                        if (!navStr.isEmpty() && !navStr.equals("N.A."))
                            return new BigDecimal(navStr);
                    }
                }
            }
        } catch (Exception e) {
            log.warning("fetchNavForDate failed " + schemeCode +
                        " on " + date + ": " + e.getMessage());
        }
        return null;
    }

    private String[] downloadBulkFile() throws Exception {
        HttpURLConnection conn =
                (HttpURLConnection) new URL(AMFI_BULK_URL).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(60000);
        conn.setRequestProperty("User-Agent", "Mozilla/5.0");

        int status = conn.getResponseCode();
        log.info("AMFI HTTP status: " + status);

        if (status != 200)
            throw new RuntimeException("NAVAll.txt returned HTTP " + status);

        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
            String line;
            while ((line = br.readLine()) != null)
                sb.append(line).append("\n");
        }
        return sb.toString().split("\n");
    }

    /**
     * Date is ALWAYS the last non-empty column in AMFI file.
     * Some funds have 5 columns, some have 8.
     * Fixed index 7 fails for funds with fewer columns.
     * This finds the last non-empty value from the right.
     */
    private String extractLastNonEmpty(String[] parts) {
        for (int i = parts.length - 1; i >= 0; i--) {
            String val = parts[i].trim();
            if (!val.isEmpty()) return val;
        }
        return "";
    }

    /**
     * Parses "29-May-2026" → LocalDate(2026-05-29)
     * Returns null on failure — never falls back to LocalDate.now()
     */
    private LocalDate parseBulkDate(String dateStr) {
        try {
            return LocalDate.parse(dateStr.trim(), AMFI_DATE_FMT);
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Integer> buildResult(int u, int n, int f) {
        Map<String, Integer> r = new HashMap<>();
        r.put("updated",  u);
        r.put("notFound", n);
        r.put("failed",   f);
        return r;
    }
}
