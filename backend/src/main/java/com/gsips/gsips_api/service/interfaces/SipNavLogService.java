package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.InstalmentReceiptDTO;
import com.gsips.gsips_api.dto.RecordInstalmentDTO;
import com.gsips.gsips_api.entity.SipNavLog;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface SipNavLogService {

    /**
     * Records one monthly instalment.
     * Auto-fetches NAV from AMFI for linked funds.
     * Returns receipt with CURRENT goal splits.
     */
    InstalmentReceiptDTO recordInstalment(UUID sipId, RecordInstalmentDTO dto);

    /**
     * Get all instalments for a SIP as dynamic receipts.
     * Goal splits are calculated from CURRENT goals —
     * so adding/editing goals later reflects in all receipts.
     */
    List<InstalmentReceiptDTO> getReceiptsBySip(UUID sipId);

    /**
     * Get single instalment receipt dynamically.
     * Goal splits calculated from current goals at time of call.
     */
    InstalmentReceiptDTO getReceipt(long instalmentId);

    // Raw entity access — for internal use
    List<SipNavLog> getBySip(UUID sipId);

    BigDecimal sumTotalUnits(UUID sipId);
    BigDecimal sumTotalAmount(UUID sipId);
}
