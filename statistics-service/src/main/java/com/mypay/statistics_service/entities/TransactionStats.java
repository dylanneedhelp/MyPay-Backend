package com.mypay.statistics_service.entities;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Document(indexName = "transaction_stats")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionStats {
    @Id
    private String transactionId;

    @Field(type = FieldType.Keyword)
    private String referenceId;

    @Field(type = FieldType.Keyword)
    private String transactionType;

    @Field(type = FieldType.Double)
    private BigDecimal amount;

    @Field(type = FieldType.Double)
    private BigDecimal feeAmount;

    @Field(type = FieldType.Keyword)
    private String status;

    @Field(type = FieldType.Date, format = {}, pattern = "uuuu-MM-dd'T'HH:mm:ss.SSS || uuuu-MM-dd'T'HH:mm:ss || uuuu-MM-dd || epoch_millis")
    private LocalDateTime createdAt;
}
