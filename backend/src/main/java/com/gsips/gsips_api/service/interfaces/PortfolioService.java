package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.*;
import java.util.UUID;

public interface PortfolioService {
    PortfolioSummaryDTO    getSummary(UUID accountId);
    PortfolioAllocationDTO getAllocation(UUID accountId);
    PortfolioPerformanceDTO getPerformance(UUID accountId);
}
