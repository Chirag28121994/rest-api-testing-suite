package com.api.tests.users;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;
import lombok.Data;

/** Request body for POST /users */
@Data
@Builder
public class CreateUserRequest {
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String username;
    private String password;
    private String role;
    private Address address;

    @Data
    @Builder
    public static class Address {
        private String street;
        private String city;
        private String country;
        private String zipCode;
    }
}
