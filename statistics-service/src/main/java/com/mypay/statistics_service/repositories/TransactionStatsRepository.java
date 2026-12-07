package com.mypay.statistics_service.repositories;

import com.mypay.statistics_service.entities.TransactionStats;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TransactionStatsRepository extends ElasticsearchRepository<TransactionStats, String> {
}
