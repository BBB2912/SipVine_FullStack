package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "SIP count breakdown by status")
public class SipCountDTO {

    @Schema(description = "Total number of SIPs")
    private long total;

    @Schema(description = "Active SIPs")
    private long active;

    @Schema(description = "Paused SIPs")
    private long paused;

    @Schema(description = "Completed SIPs")
    private long completed;

    @Schema(description = "Cancelled SIPs")
    private long cancelled;

    public SipCountDTO() {}

    public SipCountDTO(long total, long active, long paused,
                       long completed, long cancelled) {
        this.total     = total;
        this.active    = active;
        this.paused    = paused;
        this.completed = completed;
        this.cancelled = cancelled;
    }

    public long getTotal()     { return total; }
    public long getActive()    { return active; }
    public long getPaused()    { return paused; }
    public long getCompleted() { return completed; }
    public long getCancelled() { return cancelled; }
    public void setTotal(long total)         { this.total = total; }
    public void setActive(long active)       { this.active = active; }
    public void setPaused(long paused)       { this.paused = paused; }
    public void setCompleted(long completed) { this.completed = completed; }
    public void setCancelled(long cancelled) { this.cancelled = cancelled; }
}
