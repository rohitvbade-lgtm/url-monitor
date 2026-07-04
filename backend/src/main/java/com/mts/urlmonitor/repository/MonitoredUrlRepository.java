package com.mts.urlmonitor.repository;

import com.mts.urlmonitor.model.MonitoredUrl;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonitoredUrlRepository extends JpaRepository<MonitoredUrl, Long> {

    boolean existsByUrlAndActiveTrue(String url);

    Optional<MonitoredUrl> findByIdAndActiveTrue(Long id);

    List<MonitoredUrl> findAllByActiveTrueOrderByCreatedAtDesc();
}
