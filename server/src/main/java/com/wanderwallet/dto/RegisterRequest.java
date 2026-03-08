package com.wanderwallet.dto;

import lombok.Data;

/**
 * Request body for user registration.
 */
@Data
public class RegisterRequest {
    private String username;
    private String password;
    private String email;
}
