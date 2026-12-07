package com.mypay.customer_service.services;

import com.mypay.customer_service.Exception.AppException;
import com.mypay.customer_service.Exception.ErrorCode;
import com.mypay.customer_service.dtos.request.AddTicketMessageRequest;
import com.mypay.customer_service.dtos.request.CreateTicketRequest;
import com.mypay.customer_service.dtos.request.PublicAppealRequest;
import com.mypay.customer_service.dtos.request.UpdateTicketStatusRequest;
import com.mypay.customer_service.dtos.response.*;
import com.mypay.customer_service.entities.Customer;
import com.mypay.customer_service.entities.SupportTicket;
import com.mypay.customer_service.entities.TicketMessage;
import com.mypay.customer_service.entities.enums.SenderType;
import com.mypay.customer_service.entities.enums.TicketCategory;
import com.mypay.customer_service.entities.enums.TicketPriority;
import com.mypay.customer_service.entities.enums.TicketStatus;
import com.mypay.customer_service.repositories.CustomerRepository;
import com.mypay.customer_service.repositories.SupportTicketRepository;
import com.mypay.customer_service.repositories.TicketMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SupportTicketService {

    private final SupportTicketRepository supportTicketRepository;
    private final TicketMessageRepository ticketMessageRepository;
    private final CustomerRepository customerRepository;

    @Transactional
    public TicketDetailResponse createTicket(String accountId, CreateTicketRequest request) {
        Customer customer = customerRepository.findByAccountId(accountId);
        String customerName = customer != null ? customer.getFullName() : "Khách hàng MyPay";
        String customerPhone = customer != null ? customer.getPhoneNumber() : "";
        String avatarUrl = customer != null ? customer.getAvatarUrl() : null;

        // Sinh mã ticket: TK-YYYYMMDD-xxx
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        int randomSuffix = ThreadLocalRandom.current().nextInt(100, 999);
        String ticketCode = String.format("TK-%s-%03d", datePart, randomSuffix);

        SupportTicket ticket = SupportTicket.builder()
                .ticketCode(ticketCode)
                .accountId(accountId)
                .customerName(customerName)
                .customerPhone(customerPhone)
                .category(request.getCategory())
                .priority(request.getPriority() != null ? request.getPriority() : TicketPriority.MEDIUM)
                .status(TicketStatus.OPEN)
                .subject(request.getSubject())
                .description(request.getDescription())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        SupportTicket savedTicket = supportTicketRepository.save(ticket);

        // Tạo tin nhắn khởi tạo đầu tiên từ khách hàng
        TicketMessage initialMessage = TicketMessage.builder()
                .ticketId(savedTicket.getId())
                .senderId(accountId)
                .senderType(SenderType.CUSTOMER)
                .senderName(customerName)
                .message(request.getDescription())
                .createdAt(LocalDateTime.now())
                .build();
        ticketMessageRepository.save(initialMessage);

        return mapToDetailResponse(savedTicket, avatarUrl);
    }

    @Transactional
    public TicketDetailResponse createPublicAppealTicket(PublicAppealRequest request) {
        String identifier = request.getIdentifier() != null ? request.getIdentifier().trim() : "";
        Customer customer = null;
        if (!identifier.isEmpty()) {
            customer = customerRepository.findByPhoneNumber(identifier);
            if (customer == null) {
                customer = customerRepository.findByAccountId(identifier);
            }
        }

        String accountId = customer != null ? customer.getAccountId() : ("APPEAL-" + (identifier.isEmpty() ? "GUEST" : identifier));
        String customerName = (request.getFullName() != null && !request.getFullName().trim().isEmpty())
                ? request.getFullName().trim()
                : (customer != null && customer.getFullName() != null ? customer.getFullName() : identifier);
        String customerPhone = (request.getPhoneNumber() != null && !request.getPhoneNumber().trim().isEmpty())
                ? request.getPhoneNumber().trim()
                : (customer != null && customer.getPhoneNumber() != null ? customer.getPhoneNumber() : "");

        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        int randomSuffix = ThreadLocalRandom.current().nextInt(100, 999);
        String ticketCode = String.format("KN-%s-%03d", datePart, randomSuffix);

        String subject = "[KHIẾU NẠI MỞ KHÓA] " + identifier + " - " + customerName;
        String fullDescription = "Yêu cầu khiếu nại mở khóa tài khoản từ khách hàng:\n"
                + "• Định danh/Tài khoản: " + identifier + "\n"
                + "• Họ và tên: " + customerName + "\n"
                + "• Số điện thoại liên hệ: " + (customerPhone.isEmpty() ? "Chưa cung cấp" : customerPhone) + "\n"
                + "• Số CCCD/CMND: " + (request.getIdCardNumber() != null && !request.getIdCardNumber().trim().isEmpty() ? request.getIdCardNumber().trim() : "Chưa cung cấp") + "\n"
                + "• Căn cứ / Lý do khiếu nại: " + request.getReason();

        SupportTicket ticket = SupportTicket.builder()
                .ticketCode(ticketCode)
                .accountId(accountId)
                .customerName(customerName)
                .customerPhone(customerPhone)
                .category(TicketCategory.ACCOUNT_SECURITY)
                .priority(TicketPriority.URGENT)
                .status(TicketStatus.OPEN)
                .subject(subject)
                .description(fullDescription)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        SupportTicket savedTicket = supportTicketRepository.save(ticket);

        TicketMessage initialMessage = TicketMessage.builder()
                .ticketId(savedTicket.getId())
                .senderId(accountId)
                .senderType(SenderType.CUSTOMER)
                .senderName(customerName)
                .message(fullDescription)
                .createdAt(LocalDateTime.now())
                .build();
        ticketMessageRepository.save(initialMessage);

        return mapToDetailResponse(savedTicket, customer != null ? customer.getAvatarUrl() : null);
    }

    @Transactional(readOnly = true)
    public List<TicketSummaryResponse> getCustomerTickets(String accountId) {
        List<SupportTicket> tickets = supportTicketRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
        return tickets.stream()
                .map(this::mapToSummaryResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TicketDetailResponse getTicketDetail(Long ticketId) {
        SupportTicket ticket = supportTicketRepository.findById(ticketId)
                .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));

        Customer customer = customerRepository.findByAccountId(ticket.getAccountId());
        String avatarUrl = customer != null ? customer.getAvatarUrl() : null;

        return mapToDetailResponse(ticket, avatarUrl);
    }

    @Transactional
    public TicketDetailResponse addCustomerMessage(String accountId, Long ticketId, AddTicketMessageRequest request) {
        SupportTicket ticket = supportTicketRepository.findById(ticketId)
                .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));

        if (!ticket.getAccountId().equals(accountId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        Customer customer = customerRepository.findByAccountId(accountId);
        String customerName = customer != null ? customer.getFullName() : "Khách hàng";

        TicketMessage message = TicketMessage.builder()
                .ticketId(ticket.getId())
                .senderId(accountId)
                .senderType(SenderType.CUSTOMER)
                .senderName(customerName)
                .message(request.getMessage())
                .createdAt(LocalDateTime.now())
                .build();
        ticketMessageRepository.save(message);

        // Cập nhật thời gian và nếu trạng thái trước đó đã giải quyết nhưng KH hỏi lại, đổi về IN_PROGRESS
        if (ticket.getStatus() == TicketStatus.RESOLVED) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
        }
        ticket.setUpdatedAt(LocalDateTime.now());
        supportTicketRepository.save(ticket);

        String avatarUrl = customer != null ? customer.getAvatarUrl() : null;
        return mapToDetailResponse(ticket, avatarUrl);
    }

    @Transactional
    public TicketDetailResponse addStaffMessage(String staffAccountId, String staffName, Long ticketId, AddTicketMessageRequest request, SenderType senderType) {
        SupportTicket ticket = supportTicketRepository.findById(ticketId)
                .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));

        TicketMessage message = TicketMessage.builder()
                .ticketId(ticket.getId())
                .senderId(staffAccountId)
                .senderType(senderType != null ? senderType : SenderType.SUPPORT)
                .senderName(staffName != null ? staffName : "CSKH MyPay")
                .message(request.getMessage())
                .createdAt(LocalDateTime.now())
                .build();
        ticketMessageRepository.save(message);

        // Nếu ticket đang ở trạng thái OPEN, tự động chuyển sang IN_PROGRESS khi nhân viên trả lời
        if (ticket.getStatus() == TicketStatus.OPEN) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
        }
        if (ticket.getAssignedTo() == null || ticket.getAssignedTo().trim().isEmpty()) {
            ticket.setAssignedTo(staffName != null ? staffName : "CSKH MyPay");
        }
        ticket.setUpdatedAt(LocalDateTime.now());
        supportTicketRepository.save(ticket);

        Customer customer = customerRepository.findByAccountId(ticket.getAccountId());
        String avatarUrl = customer != null ? customer.getAvatarUrl() : null;
        return mapToDetailResponse(ticket, avatarUrl);
    }

    @Transactional
    public TicketDetailResponse updateTicketStatus(Long ticketId, UpdateTicketStatusRequest request) {
        SupportTicket ticket = supportTicketRepository.findById(ticketId)
                .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));

        if (request.getStatus() != null) {
            ticket.setStatus(request.getStatus());
            if (request.getStatus() == TicketStatus.RESOLVED) {
                ticket.setResolvedAt(LocalDateTime.now());
            }
        }
        if (request.getPriority() != null) {
            ticket.setPriority(request.getPriority());
        }
        if (request.getAssignedTo() != null && !request.getAssignedTo().trim().isEmpty()) {
            ticket.setAssignedTo(request.getAssignedTo().trim());
        }
        if (request.getResolutionNote() != null && !request.getResolutionNote().trim().isEmpty()) {
            ticket.setResolutionNote(request.getResolutionNote().trim());
        }

        ticket.setUpdatedAt(LocalDateTime.now());
        SupportTicket updated = supportTicketRepository.save(ticket);

        Customer customer = customerRepository.findByAccountId(ticket.getAccountId());
        String avatarUrl = customer != null ? customer.getAvatarUrl() : null;
        return mapToDetailResponse(updated, avatarUrl);
    }

    @Transactional(readOnly = true)
    public List<TicketSummaryResponse> getAdminTickets(TicketStatus status, TicketCategory category, TicketPriority priority, String search) {
        Specification<SupportTicket> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (search != null && !search.trim().isEmpty()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                Predicate searchPredicate = cb.or(
                        cb.like(cb.lower(root.get("ticketCode")), pattern),
                        cb.like(cb.lower(root.get("customerName")), pattern),
                        cb.like(cb.lower(root.get("customerPhone")), pattern),
                        cb.like(cb.lower(root.get("subject")), pattern)
                );
                predicates.add(searchPredicate);
            }

            query.orderBy(cb.desc(root.get("createdAt")));
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        List<SupportTicket> tickets = supportTicketRepository.findAll(spec);
        return tickets.stream()
                .map(this::mapToSummaryResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public HelpdeskOverviewResponse getHelpdeskOverview() {
        long total = supportTicketRepository.countTotalTickets();
        long open = supportTicketRepository.countByStatus(TicketStatus.OPEN);
        long inProgress = supportTicketRepository.countByStatus(TicketStatus.IN_PROGRESS);
        long resolved = supportTicketRepository.countByStatus(TicketStatus.RESOLVED);
        long closed = supportTicketRepository.countByStatus(TicketStatus.CLOSED);

        return HelpdeskOverviewResponse.builder()
                .totalTickets(total)
                .openTickets(open)
                .inProgressTickets(inProgress)
                .resolvedTickets(resolved)
                .closedTickets(closed)
                .build();
    }

    private TicketSummaryResponse mapToSummaryResponse(SupportTicket ticket) {
        List<TicketMessage> messages = ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(ticket.getId());
        return TicketSummaryResponse.builder()
                .id(ticket.getId())
                .ticketCode(ticket.getTicketCode())
                .accountId(ticket.getAccountId())
                .customerName(ticket.getCustomerName())
                .customerPhone(ticket.getCustomerPhone())
                .category(ticket.getCategory())
                .priority(ticket.getPriority())
                .status(ticket.getStatus())
                .subject(ticket.getSubject())
                .description(ticket.getDescription())
                .assignedTo(ticket.getAssignedTo())
                .resolutionNote(ticket.getResolutionNote())
                .messageCount(messages.size())
                .createdAt(ticket.getCreatedAt())
                .updatedAt(ticket.getUpdatedAt())
                .resolvedAt(ticket.getResolvedAt())
                .build();
    }

    private TicketDetailResponse mapToDetailResponse(SupportTicket ticket, String avatarUrl) {
        List<TicketMessage> messages = ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(ticket.getId());
        List<TicketMessageResponse> messageResponses = messages.stream()
                .map(m -> TicketMessageResponse.builder()
                        .id(m.getId())
                        .ticketId(m.getTicketId())
                        .senderId(m.getSenderId())
                        .senderType(m.getSenderType())
                        .senderName(m.getSenderName())
                        .message(m.getMessage())
                        .createdAt(m.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return TicketDetailResponse.builder()
                .id(ticket.getId())
                .ticketCode(ticket.getTicketCode())
                .accountId(ticket.getAccountId())
                .customerName(ticket.getCustomerName())
                .customerPhone(ticket.getCustomerPhone())
                .customerAvatar(avatarUrl)
                .category(ticket.getCategory())
                .priority(ticket.getPriority())
                .status(ticket.getStatus())
                .subject(ticket.getSubject())
                .description(ticket.getDescription())
                .assignedTo(ticket.getAssignedTo())
                .resolutionNote(ticket.getResolutionNote())
                .createdAt(ticket.getCreatedAt())
                .updatedAt(ticket.getUpdatedAt())
                .resolvedAt(ticket.getResolvedAt())
                .messages(messageResponses)
                .build();
    }
}
