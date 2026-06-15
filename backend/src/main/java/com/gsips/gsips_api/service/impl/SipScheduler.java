package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.RecordInstalmentDTO;
import com.gsips.gsips_api.entity.Sip;
import com.gsips.gsips_api.repository.SipRepository;
import com.gsips.gsips_api.service.interfaces.SipNavLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * GSIPS Nightly Scheduler
 *
 * 1. NAV UPDATE — 11:00 PM daily
 *    Downloads www.amfiindia.com/spages/NAVAll.txt
 *    Updates all active funds in one HTTP call.
 *    Uses 4 parallel threads for DB writes — fast.
 *
 * 2. SIP INSTALMENTS — 9:00 AM and 6:00 PM daily
 */
@Component
public class SipScheduler {

    private static final Logger log =
            Logger.getLogger(SipScheduler.class.getName());

    @Autowired private AmfiNavService   amfiNavService;
    @Autowired private SipRepository    sipRepo;
    @Autowired private SipNavLogService navLogService;

    // ── NAV UPDATE — 11 PM ────────────────────────────────────────────────

    @Scheduled(cron = "0 0 23 * * *")
    public void updateAllFundNavs() {
        long startMs = System.currentTimeMillis();

        log.info("════════════════════════════════════════════════");
        log.info("GSIPS NAV Scheduler starting — " + LocalDateTime.now());
        log.info("Source: www.amfiindia.com/spages/NAVAll.txt");
        log.info("════════════════════════════════════════════════");

        try {
            Map<String, Integer> result =
                    amfiNavService.fetchAndUpdateAllFunds();

            int updated  = result.getOrDefault("updated",  0);
            int notFound = result.getOrDefault("notFound", 0);
            int failed   = result.getOrDefault("failed",   0);
            long seconds = (System.currentTimeMillis() - startMs) / 1000;

            log.info("════════════════════════════════════════════════");
            log.info("NAV Update complete in " + seconds + "s:");
            log.info("  ✅ Updated  : " + updated  + " fund(s)");
            log.info("  ⚠  Not found: " + notFound + " fund(s)");
            log.info("  ❌ Failed   : " + failed   + " fund(s)");

            if (notFound > 0)
                log.warning("Some funds not found. " +
                            "Verify amfi_scheme_code in DB.");
            if (failed > 0)
                log.warning("Some funds failed. " +
                            "Check GET /api/funds/nav-failed.");

            log.info("All portfolio/goal APIs now use tonight's NAV.");
            log.info("════════════════════════════════════════════════");

        } catch (Exception e) {
            log.severe("NAV Scheduler FAILED: " + e.getMessage());
        }
    }

    // ── SIP INSTALMENTS — 9 AM and 6 PM ──────────────────────────────────

    @Scheduled(cron = "0 0 9 * * *")
    public void morningInstalmentRun() {
        log.info("SIP Scheduler — Morning run (9:00 AM)");
        processInstalments();
    }

    @Scheduled(cron = "0 0 18 * * *")
    public void eveningInstalmentRun() {
        log.info("SIP Scheduler — Evening run (6:00 PM)");
        processInstalments();
    }

    public void processInstalments() {
        LocalDate today    = LocalDate.now();
        int       todayDay = today.getDayOfMonth();

        log.info("Processing SIPs due on day " + todayDay);

        List<Sip> dueSips = sipRepo
                .findByStatusAndSipDayAndDeletedAtIsNull("active", todayDay);

        if (dueSips.isEmpty()) {
            log.info("No SIPs due today (day " + todayDay + ").");
            return;
        }

        log.info("Found " + dueSips.size() + " SIP(s) due today.");

        int success = 0;
        int skipped = 0;
        int failed  = 0;

        for (Sip sip : dueSips) {
            try {
                RecordInstalmentDTO dto = new RecordInstalmentDTO();
                dto.setInstalmentDate(today);
                navLogService.recordInstalment(sip.getId(), dto);
                success++;
                log.info("✅ Instalment recorded — SIP: " + sip.getId());
            } catch (Exception e) {
                String msg = e.getMessage() != null ? e.getMessage() : "";
                if (msg.contains("already exists")) {
                    skipped++;
                } else {
                    failed++;
                    log.warning("❌ Failed — SIP: " + sip.getId() +
                                " | " + msg);
                }
            }
        }

        log.info("Run complete — ✅ " + success +
                 " | ⏭ " + skipped + " | ❌ " + failed);
    }
}
