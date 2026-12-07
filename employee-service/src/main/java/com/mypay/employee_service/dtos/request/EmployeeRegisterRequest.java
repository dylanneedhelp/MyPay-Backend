package com.mypay.employee_service.dtos.request;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EmployeeRegisterRequest {
     String username;
     String password;
     String email;
     String fullName;
     String role;
}