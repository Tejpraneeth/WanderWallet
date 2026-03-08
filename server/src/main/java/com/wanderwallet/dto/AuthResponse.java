package com.wanderwallet.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Response body containing the JWT token after successful login.
 */
@Data
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private String username;
}
