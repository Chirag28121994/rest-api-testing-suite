package com.api.tests.users;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserResponse {
    private String  id;
    private String  firstName;
    private String  lastName;
    private String  email;
    private String  username;
    private String  status;
    private String  role;
    private String  createdAt;
    private String  updatedAt;
}
