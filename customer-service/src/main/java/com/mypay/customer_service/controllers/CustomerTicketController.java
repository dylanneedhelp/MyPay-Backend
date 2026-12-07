package com.mypay.customer_service.controllers;

import com.mypay.customer_service.dtos.request.AddTicketMessageRequest;
import com.mypay.customer_service.dtos.request.CreateTicketRequest;
import com.mypay.customer_service.dtos.request.PublicAppealRequest;
import com.mypay.customer_service.dtos.response.ApiResponse;
import com.mypay.customer_service.dtos.response.TicketDetailResponse;
import com.mypay.customer_service.dtos.response.TicketSummaryResponse;
import com.mypay.customer_service.services.SupportTicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/customers/tickets")
@RequiredArgsConstructor
public class CustomerTicketController {

    private final SupportTicketService supportTicketService;

    @PostMapping("/public-appeal")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> submitPublicAppeal(
            @RequestBody @Valid PublicAppealRequest request) {
        TicketDetailResponse response = supportTicketService.createPublicAppealTicket(request);
        return ResponseEntity.ok(ApiResponse.<TicketDetailResponse>builder()
                .code(1000)
                .message("Gửi khiếu nại mở khóa tài khoản thành công. Ban Quản trị sẽ tiếp nhận xử lý!")
                .data(response)
                .build());
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TicketDetailResponse>> createTicket(
            Principal principal,
            @RequestBody @Valid CreateTicketRequest request) {
        TicketDetailResponse response = supportTicketService.createTicket(principal.getName(), request);
        return ResponseEntity.ok(ApiResponse.<TicketDetailResponse>builder()
                .code(1000)
                .message("Gửi yêu cầu khiếu nại / hỗ trợ thành công")
                .data(response)
                .build());
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TicketSummaryResponse>>> getMyTickets(Principal principal) {
        List<TicketSummaryResponse> tickets = supportTicketService.getCustomerTickets(principal.getName());
        return ResponseEntity.ok(ApiResponse.<List<TicketSummaryResponse>>builder()
                .code(1000)
                .message("Lấy danh sách yêu cầu hỗ trợ thành công")
                .data(tickets)
                .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> getTicketDetail(
            @PathVariable Long id) {
        TicketDetailResponse ticket = supportTicketService.getTicketDetail(id);
        return ResponseEntity.ok(ApiResponse.<TicketDetailResponse>builder()
                .code(1000)
                .message("Lấy chi tiết yêu cầu hỗ trợ thành công")
                .data(ticket)
                .build());
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> addMessage(
            Principal principal,
            @PathVariable Long id,
            @RequestBody @Valid AddTicketMessageRequest request) {
        TicketDetailResponse updated = supportTicketService.addCustomerMessage(principal.getName(), id, request);
        return ResponseEntity.ok(ApiResponse.<TicketDetailResponse>builder()
                .code(1000)
                .message("Gửi phản hồi thành công")
                .data(updated)
                .build());
    }
}
