package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.SipGoal;
import java.util.List;
import java.util.UUID;

public interface SipGoalService {
    SipGoal addGoal(UUID sipId, CreateSipGoalDTO dto);
    SipGoal getById(UUID goalId);
    List<SipGoal> getBySip(UUID sipId);
    List<SipGoal> getAll();
    List<SipGoal> getByAccount(UUID accountId); // investor's own goals across all SIPs
    SipGoal updateGoal(UUID goalId, UpdateSipGoalDTO dto);
    void deleteGoal(UUID goalId);
    void deleteAllForSip(UUID sipId);
    GoalProgressDTO getProgress(UUID goalId);
    GoalProjectionDTO getProjection(UUID goalId);
}
