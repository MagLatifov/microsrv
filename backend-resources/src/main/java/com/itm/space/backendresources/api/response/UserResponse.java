package com.itm.space.backendresources.api.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@Builder
public class UserResponse {
    @Builder.Default
    private final UUID id = null;

    @Builder.Default
    private final String username = null;

    private final String firstName;
    private final String lastName;
    private final String email;
    private final List<String> roles;
    private final List<String> groups;
}
