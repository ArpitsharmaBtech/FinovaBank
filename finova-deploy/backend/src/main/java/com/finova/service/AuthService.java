package com.finova.service;

import com.finova.dto.Requests.*;
import com.finova.dto.Responses.*;
import com.finova.security.AuthUser;

public interface AuthService {
    OtpIssuedResponse register(RegisterRequest request);
    RegistrationResponse verifyRegistration(OtpVerifyRequest request);
    OtpIssuedResponse resendOtp(ResendOtpRequest request);
    AuthResponse login(LoginRequest request);
    OtpIssuedResponse forgotPassword(ForgotPasswordRequest request);
    MessageResponse resetPassword(ResetPasswordRequest request);
    void logout(AuthUser user);
}
