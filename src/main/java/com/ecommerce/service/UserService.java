package com.ecommerce.service;

import com.ecommerce.dto.response.UserResponse;

public interface UserService {
    UserResponse getProfile(Long tenantId, Long userId);
    UserResponse updateProfile(Long tenantId, Long userId, String firstName, String lastName);
    void changePassword(Long tenantId, Long userId, String currentPassword, String newPassword);
}
