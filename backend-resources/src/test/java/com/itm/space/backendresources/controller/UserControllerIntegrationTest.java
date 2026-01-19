package com.itm.space.backendresources.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itm.space.backendresources.BaseIntegrationTest;
import com.itm.space.backendresources.api.request.UserRequest;
import com.itm.space.backendresources.api.response.UserResponse;
import com.itm.space.backendresources.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.RoleMappingResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.GroupRepresentation;
import org.keycloak.representations.idm.MappingsRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import javax.ws.rs.core.Response;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class UserControllerIntegrationTest extends BaseIntegrationTest {

    @MockBean
    private Keycloak keycloakClient;

    @MockBean
    private UserMapper userMapper;

    @Autowired
    private ObjectMapper objectMapper;

    private RealmResource realmResource;
    private UsersResource usersResource;


    @BeforeEach
    void setUp() throws URISyntaxException {

        realmResource = mock(RealmResource.class);
        usersResource = mock(UsersResource.class);

        when(keycloakClient.realm(anyString())).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);

        setupCreateUserResponse();
    }

    private void setupCreateUserResponse() throws URISyntaxException {
        Response response = mock(Response.class);
        javax.ws.rs.core.Response.StatusType statusType = mock(javax.ws.rs.core.Response.StatusType.class);

        when(response.getStatusInfo()).thenReturn(statusType);
        when(statusType.getFamily()).thenReturn(javax.ws.rs.core.Response.Status.Family.SUCCESSFUL);
        when(statusType.getStatusCode()).thenReturn(201);
        when(response.getLocation()).thenReturn(new URI("http://localhost/auth/admin/realms/myrealm/users/123"));

        when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
    }

    @Test
    @WithMockUser(username = "test-user", roles = "MODERATOR")
    void helloEndpoint_ShouldReturnAuthenticatedUserName() throws Exception {
        mvc.perform(get("/api/users/hello"))
                .andExpect(status().isOk())
                .andExpect(content().string("test-user"));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void createUser_WithoutModeratorRole_ShouldReturnForbidden() throws Exception {
        UserRequest userRequest = createValidUserRequest();

        MockHttpServletRequestBuilder request = post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(userRequest));

        mvc.perform(request)
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "moderator", roles = "MODERATOR")
    void createUser_WithModeratorRole_ShouldCreateUser() throws Exception {
        Response response = mock(Response.class);
        Response.StatusType statusType = mock(Response.StatusType.class);
        when(statusType.getStatusCode()).thenReturn(201);
        when(statusType.getFamily()).thenReturn(Response.Status.Family.SUCCESSFUL);

        when(response.getStatus()).thenReturn(201);
        when(response.getStatusInfo()).thenReturn(statusType);
        when(response.getLocation()).thenReturn(new URI("http://localhost/123"));

        UsersResource usersResource = mock(UsersResource.class);
        RealmResource realmResource = mock(RealmResource.class);
        when(keycloakClient.realm(anyString())).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
        when(usersResource.create(any())).thenReturn(response);

        String userRequestJson = """
        {
            "username": "testuser",
            "email": "test@example.com",
            "password": "Password123!",
            "firstName": "John",
            "lastName": "Doe"
        }
        """;

        // Выполнение запроса
        mvc.perform(post("/api/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MODERATOR")))// если требуется
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userRequestJson))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = "moderator", roles = "MODERATOR")
    void getUserById_WithModeratorRole_ShouldReturnUser() throws Exception {

        UUID userId = UUID.randomUUID();
        String userIdString = userId.toString();

        UserResource userResource = mock(UserResource.class);
        when(usersResource.get(userIdString)).thenReturn(userResource);

        UserRepresentation userRepresentation = new UserRepresentation();
        userRepresentation.setId(userIdString);
        userRepresentation.setUsername("testuser");
        userRepresentation.setEmail("test@example.com");
        userRepresentation.setFirstName("John");
        userRepresentation.setLastName("Doe");
        userRepresentation.setEnabled(true);

        when(userResource.toRepresentation()).thenReturn(userRepresentation);

        RoleMappingResource roleMappingResource = mock(RoleMappingResource.class);
        when(userResource.roles()).thenReturn(roleMappingResource);

        MappingsRepresentation mappingsRepresentation = mock(MappingsRepresentation.class);
        when(roleMappingResource.getAll()).thenReturn(mappingsRepresentation);

        List<RoleRepresentation> roles = new ArrayList<>();
        RoleRepresentation role = new RoleRepresentation();
        role.setName("ROLE_USER");
        roles.add(role);
        when(mappingsRepresentation.getRealmMappings()).thenReturn(roles);

        List<GroupRepresentation> groups = new ArrayList<>();
        when(userResource.groups()).thenReturn(groups);

        // Настройка маппера
        UserResponse expectedResponse = UserResponse.builder()
                .email("test@example.com")
                .firstName("John")
                .lastName("Doe")
                .roles(List.of("ROLE_USER"))
                .groups(List.of())
                .build();

        when(userMapper.userRepresentationToUserResponse(
                eq(userRepresentation),
                eq(roles),
                eq(groups)
        )).thenReturn(expectedResponse);

        // When & Then
        mvc.perform(get("/api/users/{id}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"))
                .andExpect(jsonPath("$.groups").isEmpty());
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void getUserById_WithoutModeratorRole_ShouldReturnForbidden() throws Exception {
        UUID userId = UUID.randomUUID();

        mvc.perform(get("/api/users/{id}", userId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "moderator", roles = "MODERATOR")
    void createUser_WithInvalidData_ShouldReturnBadRequest() throws Exception {

        UserRequest invalidRequest = UserRequest.builder()
                .username("")
                .email("invalid-email")
                .build();


        MockHttpServletRequestBuilder request = post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest));

        mvc.perform(request)
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "moderator", roles = "MODERATOR")
    void getUserById_WithNonExistentUser_ShouldHandleException() throws Exception {

        UUID nonExistentUserId = UUID.randomUUID();
        String userIdString = nonExistentUserId.toString();

        UserResource userResource = mock(UserResource.class);
        when(usersResource.get(userIdString)).thenReturn(userResource);

        when(userResource.toRepresentation()).thenThrow(new RuntimeException("User not found"));

        mvc.perform(get("/api/users/{id}", nonExistentUserId))
                .andExpect(status().isInternalServerError());
    }

    private UserRequest createValidUserRequest() {
        return UserRequest.builder()
                .username("testuser")
                .email("test@example.com")
                .password("Password123!")
                .firstName("John")
                .lastName("Doe")
                .build();
    }

}
