package com.mypay.customer_service.controllers;

import com.mypay.customer_service.dtos.request.AddTicketMessageRequest;
import com.mypay.customer_service.dtos.request.UpdateTicketStatusRequest;
import com.mypay.customer_service.dtos.response.ApiResponse;
import com.mypay.customer_service.dtos.response.HelpdeskOverviewResponse;
import com.mypay.customer_service.dtos.response.TicketDetailResponse;
import com.mypay.customer_service.dtos.response.TicketSummaryResponse;
import com.mypay.customer_service.entities.enums.SenderType;
import com.mypay.customer_service.entities.enums.TicketCategory;
import com.mypay.customer_service.entities.enums.TicketPriority;
import com.mypay.customer_service.entities.enums.TicketStatus;
import com.mypay.customer_service.services.SupportTicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/customers/admin/tickets")
@RequiredArgsConstructor
public class AdminTicketController {

    private final SupportTicketService supportTicketService;

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<HelpdeskOverviewResponse>> getHelpdeskOverview() {
        HelpdeskOverviewResponse overview = supportTicketService.getHelpdeskOverview();
        return ResponseEntity.ok(ApiResponse.<HelpdeskOverviewResponse>builder()
                .code(1000)
                .message("Lấy thống kê Helpdesk thành công")
                .data(overview)
                .build());
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TicketSummaryResponse>>> getAllTickets(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketCategory category,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) String search) {
        List<TicketSummaryResponse> tickets = supportTicketService.getAdminTickets(status, category, priority, search);
        return ResponseEntity.ok(ApiResponse.<List<TicketSummaryResponse>>builder()
                .code(1000)
                .message("Lấy danh sách Ticket thành công")
                .data(tickets)
                .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> getTicketDetail(@PathVariable Long id) {
        TicketDetailResponse ticket = supportTicketService.getTicketDetail(id);
        return ResponseEntity.ok(ApiResponse.<TicketDetailResponse>builder()
                .code(1000)
                .message("Lấy chi tiết Ticket thành công")
                .data(ticket)
                .build());
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> updateTicketStatus(
            @PathVariable Long id,
            @RequestBody @Valid UpdateTicketStatusRequest request) {
        TicketDetailResponse updated = supportTicketService.updateTicketStatus(id, request);
        return ResponseEntity.ok(ApiResponse.<TicketDetailResponse>builder()
                .code(1000)
                .message("Cập nhật trạng thái Ticket thành công")
                .data(updated)
                .build());
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> addStaffReply(
            Principal principal,
            @PathVariable Long id,
            @RequestBody @Valid AddTicketMessageRequest request) {
        String staffId = principal != null ? principal.getName() : "ADMIN";
        TicketDetailResponse updated = supportTicketService.addStaffMessage(staffId, "CSKH MyPay", id, request, SenderType.SUPPORT);
        return ResponseEntity.ok(ApiResponse.<TicketDetailResponse>builder()
                .code(1000)
                .message("Gửi phản hồi CSKH thành công")
                .data(updated)
                .build());
    }
}
