package com.mypay.identity.dtos;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserStatsDTO {
    private String id;
    private String username;
    private LocalDateTime registrationDate;
    private String role;
}
