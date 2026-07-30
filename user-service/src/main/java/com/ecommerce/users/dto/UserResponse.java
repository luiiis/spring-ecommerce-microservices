package com.ecommerce.users.dto;

import com.ecommerce.users.model.User;
import java.io.Serializable;
import java.time.Instant;

public record UserResponse(
        Long id,
        String name,
        String email,
        String phone,
        Instant createdAt
) implements Serializable {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getCreatedAt()
        );
    }
}
