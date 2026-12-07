package com.mypay.statistics_service.repositories;

import com.mypay.statistics_service.entities.PerformanceStats;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// CODE MỚI THÊM: Repository cho PerformanceStats trên Elasticsearch
@Repository
public interface PerformanceStatsRepository extends ElasticsearchRepository<PerformanceStats, String> {
    List<PerformanceStats> findByEmployeeId(String employeeId);
}
