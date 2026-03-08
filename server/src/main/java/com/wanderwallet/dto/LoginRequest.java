package com.wanderwallet.dto;

import lombok.Data;

/**
 * Request body for user login.
 */
@Data
public class LoginRequest {
    private String username;
    private String password;
}
