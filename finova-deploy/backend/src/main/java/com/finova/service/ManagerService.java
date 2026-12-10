package com.finova.service;

import com.finova.dto.Responses.*;
import com.finova.enums.AccountStatus;

public interface ManagerService {
    ManagerDashboardDto dashboard();
    PageResponse<CustomerSummaryDto> customers(String search, AccountStatus status, int page, int size, String sortBy, String direction);
    CustomerDetailDto customerByAccountNumber(String accountNumber);
    CustomerDetailDto approve(Long userId, Long managerId);
    CustomerDetailDto reject(Long userId, Long managerId, String reason);
    CustomerDetailDto block(Long userId, Long managerId);
    CustomerDetailDto unblock(Long userId, Long managerId);
    AnalyticsDto analytics();
}
