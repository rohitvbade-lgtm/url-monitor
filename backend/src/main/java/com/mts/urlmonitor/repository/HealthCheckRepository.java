package com.mts.urlmonitor.repository;

import com.mts.urlmonitor.model.HealthCheck;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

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

    List<HealthCheck> findByMonitoredUrlIdOrderByCheckedAtDesc(Long monitoredUrlId, Pageable pageable);

    default List<HealthCheck> findRecentHistory(Long monitoredUrlId, int limit) {
        return findByMonitoredUrlIdOrderByCheckedAtDesc(monitoredUrlId, PageRequest.of(0, limit));
    }
}
