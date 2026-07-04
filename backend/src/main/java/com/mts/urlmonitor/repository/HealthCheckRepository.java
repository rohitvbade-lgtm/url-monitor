package com.mts.urlmonitor.repository;

import com.mts.urlmonitor.model.HealthCheck;
import java.util.Collection;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HealthCheckRepository extends JpaRepository<HealthCheck, Long> {

    @Query("""
            select hc
            from HealthCheck hc
            where hc.id in (
                select max(innerHc.id)
                from HealthCheck innerHc
                where innerHc.monitoredUrl.id in :monitoredUrlIds
                group by innerHc.monitoredUrl.id
            )
            """)
    List<HealthCheck> findLatestForMonitoredUrlIds(Collection<Long> monitoredUrlIds);

    List<HealthCheck> findByMonitoredUrlIdOrderByCheckedAtDescIdDesc(Long monitoredUrlId, Pageable pageable);

    @Query("""
            select hc
            from HealthCheck hc
            where hc.monitoredUrl.id = :monitoredUrlId
              and (
                  hc.checkedAt < :cursorCheckedAt
                  or (hc.checkedAt = :cursorCheckedAt and hc.id < :cursorId)
              )
            order by hc.checkedAt desc, hc.id desc
            """)
    List<HealthCheck> findHistoryPageBeforeCursor(
            @Param("monitoredUrlId") Long monitoredUrlId,
            @Param("cursorCheckedAt") Instant cursorCheckedAt,
            @Param("cursorId") Long cursorId,
            Pageable pageable
    );

    default List<HealthCheck> findRecentHistory(Long monitoredUrlId, int limit) {
        return findByMonitoredUrlIdOrderByCheckedAtDescIdDesc(monitoredUrlId, PageRequest.of(0, limit));
    }
}
