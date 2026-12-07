package com.mypay.customer_service.repositories;

import com.mypay.customer_service.entities.SupportTicket;
import com.mypay.customer_service.entities.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long>, JpaSpecificationExecutor<SupportTicket> {

    List<SupportTicket> findByAccountIdOrderByCreatedAtDesc(String accountId);

    Optional<SupportTicket> findByTicketCode(String ticketCode);

    long countByStatus(TicketStatus status);

    @Query("SELECT COUNT(t) FROM SupportTicket t")
    long countTotalTickets();
}
