package com.itm.space.backendresources.service;

import com.itm.space.backendresources.api.request.UserRequest;
import com.itm.space.backendresources.api.response.UserResponse;
import com.itm.space.backendresources.exception.BackendResourcesException;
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
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Response;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
public class UserServiceImplIntegrationTest {

    @MockBean
    private Keycloak keycloakClient;

    @Autowired
    private UserServiceImpl userService;

    private RealmResource realmResource;
    private UsersResource usersResource;

    @BeforeEach
    void setUp() {
        realmResource = mock(RealmResource.class);
        usersResource = mock(UsersResource.class);
        when(keycloakClient.realm(anyString())).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
    }

    @Test
    void getUserById_ShouldReturnFullyMappedResponse() {

        UUID userId = UUID.randomUUID();

        UserRepresentation userRep = new UserRepresentation();
        userRep.setId(userId.toString());
        userRep.setUsername("testuser");
        userRep.setFirstName("Ivan");
        userRep.setLastName("Ivanov");
        userRep.setEmail("ivan@test.com");

        UserResource userResource = mock(UserResource.class);
       // when(usersResource.get(userId.toString())).thenReturn(userResource);
        when(usersResource.get(anyString())).thenReturn(userResource);
        when(userResource.toRepresentation()).thenReturn(userRep);

        RoleMappingResource roleMappingResource = mock(RoleMappingResource.class);
        MappingsRepresentation mappings = mock(MappingsRepresentation.class);
        RoleRepresentation role = new RoleRepresentation();
        role.setName("ROLE_ADMIN");

        when(userResource.roles()).thenReturn(roleMappingResource);
        when(roleMappingResource.getAll()).thenReturn(mappings);
        when(mappings.getRealmMappings()).thenReturn(List.of(role));

        GroupRepresentation group = new GroupRepresentation();
        group.setName("Developers");
        when(userResource.groups()).thenReturn(List.of(group));

        UserResponse result = userService.getUserById(userId);

        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        assertEquals("Ivan", result.getFirstName());

        // Самое важное: проверка работы маппера
        assertTrue(result.getRoles().contains("ROLE_ADMIN"), "Роль должна быть смапплена в строку");
        assertTrue(result.getGroups().contains("Developers"), "Группа должна быть смапплена в строку");
        assertEquals(1, result.getRoles().size());
    }


    @Test
    void createUser_ShouldCreateUserSuccessfully() throws URISyntaxException {

        UserRequest userRequest = UserRequest.builder()
                .username("testuser")
                .email("test@example.com")
                .password("password123")
                .firstName("John")
                .lastName("Doe")
                .build();

        Response response = mock(Response.class);

        Response.StatusType createdStatus = Response.Status.CREATED;

        when(response.getStatus()).thenReturn(createdStatus.getStatusCode());
        when(response.getStatusInfo()).thenReturn(createdStatus);

        when(response.getLocation()).thenReturn(new URI("http://localhost/users/326d0dfc-3e70-4ac0-b889-d76f55b75f93"));

        RealmResource realmResource = mock(RealmResource.class);
        UsersResource usersResource = mock(UsersResource.class);

        when(keycloakClient.realm(anyString())).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
        when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);

        assertDoesNotThrow(() -> userService.createUser(userRequest));

        verify(usersResource, times(1)).create(any(UserRepresentation.class));

    }

    @Test
    void createUser_WhenKeycloakError_ShouldThrowException() {

        UserRequest userRequest = UserRequest.builder()
                .username("testuser")
                .email("test@example.com")
                .password("password123")
                .build();

        org.keycloak.admin.client.resource.UsersResource usersResource =
                mock(org.keycloak.admin.client.resource.UsersResource.class);

        when(keycloakClient.realm(anyString())).thenReturn(mock(org.keycloak.admin.client.resource.RealmResource.class));
        when(keycloakClient.realm(anyString()).users()).thenReturn(usersResource);

        when(usersResource.create(any(UserRepresentation.class)))
                .thenThrow(new WebApplicationException("User exists", 400));

        assertThrows(BackendResourcesException.class,
                () -> userService.createUser(userRequest));

    }

    @Test
    void getUserById_ShouldReturnUser() {

        UUID userId = UUID.randomUUID();
        UserRepresentation userRep = new UserRepresentation();
        userRep.setId(userId.toString());
        userRep.setUsername("testuser");
        userRep.setEmail("test@example.com");
        userRep.setFirstName("John");
        userRep.setLastName("Doe");

        UserResource userResource = mock(UserResource.class);
        org.keycloak.admin.client.resource.UsersResource usersResource =
                mock(org.keycloak.admin.client.resource.UsersResource.class);
        org.keycloak.admin.client.resource.RealmResource realmResource =
                mock(org.keycloak.admin.client.resource.RealmResource.class);

        when(keycloakClient.realm(anyString())).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
        when(usersResource.get(userId.toString())).thenReturn(userResource);
        when(userResource.toRepresentation()).thenReturn(userRep);

        when(userResource.roles())
                .thenReturn(mock(org.keycloak.admin.client.resource.RoleMappingResource.class));
        when(userResource.roles().getAll())
                .thenReturn(mock(org.keycloak.representations.idm.MappingsRepresentation.class));
        when(userResource.groups()).thenReturn(List.of());

        UserResponse result = userService.getUserById(userId);
        assertNotNull(result);
       // assertEquals("testuser", result.getUsername());
        assertEquals("test@example.com", result.getEmail());
    }
}
