package com.finova.service;

import com.finova.dto.Requests.*;
import com.finova.dto.Responses.*;

public interface CustomerService {
    CustomerDashboardDto dashboard(Long userId);
    AccountDto account(Long userId);
    ProfileDto profile(Long userId);
    ProfileDto updateProfile(Long userId, ProfileUpdateRequest request);
    OtpIssuedResponse requestEmailChange(Long userId, EmailChangeRequest request);
    ProfileDto verifyEmailChange(Long userId, EmailVerifyRequest request);
    MessageResponse changePassword(Long userId, ChangePasswordRequest request);
}
