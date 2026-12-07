package com.mypay.statistics_service.repositories;

import com.mypay.statistics_service.entities.UserStats;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

// CODE MỚI THÊM: Repository cho UserStats trên Elasticsearch
@Repository
public interface UserStatsRepository extends ElasticsearchRepository<UserStats, String> {
}
