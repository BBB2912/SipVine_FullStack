package com.gsips.gsips_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * GSIPS — Goal-based SIP Portfolio Tracker
 * Spring Boot 3.4.5 | Java 17 | PostgreSQL
 *
 * @EnableScheduling activates the SipScheduler which automatically
 * records monthly instalments for all active SIPs at 9 AM and 6 PM daily.
 */
@SpringBootApplication
@EnableScheduling
public class GsipsApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(GsipsApiApplication.class, args);
    }
}
