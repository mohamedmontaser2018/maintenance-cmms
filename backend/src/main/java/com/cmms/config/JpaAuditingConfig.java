package com.cmms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware", dateTimeProviderRef = "utcDateTimeProvider")
public class JpaAuditingConfig {

    @Bean
    public AuditorAware<String> auditorAware() {
        return () -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()
                    || "anonymousUser".equals(authentication.getPrincipal())) {
                return Optional.of("system");
            }
            return Optional.ofNullable(authentication.getName());
        };
    }

    /**
     * Spring Data's default DateTimeProvider stamps created_at/updated_at with
     * LocalDateTime.now() in the JVM's SYSTEM default zone. hibernate.jdbc.time_zone=UTC
     * (application.yml) then binds that LocalDateTime to the TIMESTAMPTZ column
     * AS IF it were already UTC wall-clock - on a server not running in UTC,
     * that silently skews every audit timestamp by the system's UTC offset.
     * SyncService's conflict-resolution policy compares these timestamps
     * against client-supplied OffsetDateTime values as true UTC instants, so
     * that skew would corrupt last-write-wins comparisons. Forcing the
     * provider to LocalDateTime.now(UTC) keeps the stored value genuinely UTC
     * regardless of the host machine's timezone.
     */
    @Bean
    public DateTimeProvider utcDateTimeProvider() {
        return () -> Optional.of(LocalDateTime.now(ZoneOffset.UTC));
    }
}
