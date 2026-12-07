package com.mypay.statistics_service.repositories;

import com.mypay.statistics_service.entities.LoanStats;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// CODE MỚI THÊM: Repository cho LoanStats trên Elasticsearch
@Repository
public interface LoanStatsRepository extends ElasticsearchRepository<LoanStats, String> {
    List<LoanStats> findByActorId(String actorId);
}
