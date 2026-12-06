package ma.hotel.user.service;

import ma.hotel.user.dao.UserDAO;
import ma.hotel.user.dto.UpdateUserRequest;
import ma.hotel.user.dto.UserResponse;
import ma.hotel.user.model.User;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

import org.mindrot.jbcrypt.BCrypt;

import ma.hotel.user.model.Role;
import ma.hotel.user.model.UserStatus;
import java.time.LocalDateTime;

@ExtendWith(MockitoExtension.class) // Active l'intégration Mockito avec JUnit 5.
class UserServiceTest {

    @Mock
    private UserDAO userDAO; // Crée un faux UserDAO.

    private UserService userService;

    @BeforeEach
    void setUp() { // JUnit exécute setUp() avant chaque méthode de test.
        userService = new UserService(userDAO);
    }

    @Test
    void shouldRegisterUserSuccessfully() {

        // Arrange : préparer le scénario
        when(userDAO.existsByEmail("badr@example.com"))
                .thenReturn(false);

        // Act : exécuter la méthode
        User user = userService.registerUser(
                "Badr",
                "Rami",
                "badr@example.com",
                "password123",
                "0612345678"
        );

        // Assert : vérifier le résultat
        assertNotNull(user); // Vérifie que l'inscription a retourné un utilisateur et non null.
        assertEquals("Badr", user.getFirstName()); // Vérifie que le prénom correspond à celui envoyé.
        assertEquals("badr@example.com", user.getEmail()); // Vérifie que l'email est correct.

        // Vérifier que le mot de passe est bien hashé
        assertNotEquals("password123", user.getPassword()); // Vérifie que le mot de passe stocké n'est pas en texte brut.

        assertTrue(
                BCrypt.checkpw("password123", user.getPassword()) // Elle vérifie que le hash enregistré correspond réellement au mot de passe original.
        );

        // Vérifier que save() a été appelé une seule fois
        verify(userDAO, times(1)).save(any(User.class)); // Vérifie que le DAO a bien reçu une demande d'enregistrement.

    }
    @Test
    void shouldRejectInvalidEmail() {

        assertThrows(
                IllegalArgumentException.class,
                () -> userService.registerUser(
                        "Badr",
                        "Rami",
                        "email-invalide",
                        "password123",
                        "0612345678"
                )
        );

        verify(userDAO, never()).save(any(User.class));
    }
    @Test
    void shouldRejectDuplicateEmail() {

        when(userDAO.existsByEmail("badr@example.com"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> userService.registerUser(
                        "Badr",
                        "Rami",
                        "badr@example.com",
                        "password123",
                        "0612345678"
                )
        );

        verify(userDAO, never()).save(any(User.class));
    }
    @Test
    void shouldRejectShortPassword() {

        when(userDAO.existsByEmail("badr@example.com"))
                .thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> userService.registerUser(
                        "Badr",
                        "Rami",
                        "badr@example.com",
                        "12345",
                        "0612345678"
                )
        );

        verify(userDAO, never()).save(any(User.class));
    }

    @Test 
    void shouldActivateInactiveUserSuccessfully(){
        // Arrange : preparer le scénario
        String password = "password123";

        String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());

        User user = new User(
                1L,
                "Badr",
                "Rami",
                "badr@example.com",
                hashedPassword,
                "0612345678",
                Role.CLIENT,
                UserStatus.INACTIVE,
                LocalDateTime.now(),
                null
        );
        when(userDAO.findByEmail("badr@example.com")).thenReturn(user);
        when(userDAO.updateStatus(
                eq(1L),
                eq(UserStatus.ACTIVE),
                any(LocalDateTime.class)

        )).thenReturn(true);

        // Act : exécuter la méthode
        userService.activateUser("badr@example.com", password);

        // Assert : vérifier le résultat
        assertEquals(UserStatus.ACTIVE, user.getStatus());
        assertNotNull(user.getUpdatedAt());
        verify(userDAO, times(1)).findByEmail("badr@example.com");
        verify(userDAO, times(1)).updateStatus(
                eq(1L),
                eq(UserStatus.ACTIVE),
                any(LocalDateTime.class)
        );
    }

    @Test 
    void shouldRejectBlockedUser(){

        // Arrange : preparer le scénario
        String password = "password123";
        String email = "badr@example.com";

        String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());

        User user = new User(
                1L,
                "Badr",
                "Rami",
                email,
                hashedPassword,
                "0612345678",
                Role.CLIENT,
                UserStatus.BLOCKED,
                LocalDateTime.now(),
                null
        );
        when(userDAO.findByEmail(email)).thenReturn(user);
        
        // Act & Assert : vérifier que l'exception est levée
        assertThrows(
                IllegalArgumentException.class,
                () -> userService.activateUser(email, password)
        );

        assertEquals(UserStatus.BLOCKED, user.getStatus());
        verify(userDAO, never()).updateStatus(any(Long.class), any(UserStatus.class), any(LocalDateTime.class));
    }
    @Test
    void shouldRejectIncorrectPassword() {

        // Arrange
        String email = "badr@example.com";
        String correctPassword = "password123";
        String incorrectPassword = "wrongPassword";

        String hashedPassword = BCrypt.hashpw(
                correctPassword,
                BCrypt.gensalt()
        );

        User user = new User(
                1L,
                "Badr",
                "Rami",
                email,
                hashedPassword,
                "0612345678",
                Role.CLIENT,
                UserStatus.INACTIVE,
                LocalDateTime.now(),
                null
        );

        when(userDAO.findByEmail(email))
                .thenReturn(user);

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> userService.activateUser(email, incorrectPassword)
        );

        // Vérifier que le compte reste inactif
        assertEquals(UserStatus.INACTIVE, user.getStatus());

        // Vérifier qu'aucune mise à jour n'a été effectuée
        verify(userDAO, never()).updateStatus(
                any(Long.class),
                any(UserStatus.class),
                any(LocalDateTime.class)
        );

}
@Test
void shouldRejectUnknownUser() {

    // Arrange
    String email = "unknown@example.com";
    String password = "password123";

    when(userDAO.findByEmail(email)).thenReturn(null);

    // Act & Assert
    assertThrows(
            IllegalArgumentException.class,
            () -> userService.activateUser(email, password)
    );

    // Verify
    verify(userDAO, times(1)).findByEmail(email);
}
@Test
void shouldRejectAlreadyActiveUser() {

    // Arrange
    String password = "password123";
    String email = "badr@example.com";

    User user = new User(
            1L,
            "Badr",
            "Rami",
            email,
            BCrypt.hashpw(password, BCrypt.gensalt()),
            "0612345678",
            Role.CLIENT,
            UserStatus.ACTIVE,
            LocalDateTime.now(),
            null
    );

    when(userDAO.findByEmail(email)).thenReturn(user);

    // Act & Assert
    assertThrows(
            IllegalArgumentException.class,
            () -> userService.activateUser(email, password)
    );

    // Verify
    verify(userDAO, times(1)).findByEmail(email);

    verify(userDAO, never()).updateStatus(
            any(Long.class),
            any(UserStatus.class),
            any(LocalDateTime.class)
    );
}

@Test
void shouldGetAllUsersSuccessfully() {

    // Arrange
    User user1 = new User(
            1L,
            "Badr",
            "Rami",
            "badr@example.com",
            "hashedPassword",
            "0612345678",
            Role.CLIENT,
            UserStatus.INACTIVE,
            LocalDateTime.now(),
            null
    );

    User user2 = new User(
            2L,
            "Alice",
            "Smith",
            "alice@example.com",
            "hashedPassword",
            "0612345678",
            Role.CLIENT,
            UserStatus.INACTIVE,
            LocalDateTime.now(),
            null
    );

    List<User> users = List.of(user1, user2);

    when(userDAO.findAll()).thenReturn(users);

    // Act
    List<UserResponse> responses = userService.getAllUsers();

    // Assert
    assertNotNull(responses);
    assertEquals(2, responses.size());
    assertEquals("Badr", responses.get(0).getFirstName());
    assertEquals("Alice", responses.get(1).getFirstName());

    // Verify
    verify(userDAO, times(1)).findAll();
}

@Test
void shouldGetUserByIdSuccessfully() {

    // Arrange
    Long userId = 1L;

    User user = new User(
            userId,
            "Badr",
            "Rami",
            "badr@example.com",
            "hashedPassword",
            "0612345678",
            Role.CLIENT,
            UserStatus.INACTIVE,
            LocalDateTime.now(),
            null
    );

    when(userDAO.findById(userId)).thenReturn(user);

    // Act
    UserResponse response = userService.getUserById(userId);

    // Assert
    assertNotNull(response);
    assertEquals(userId, response.getId());
    assertEquals("Badr", response.getFirstName());
    assertEquals("Rami", response.getLastName());
    assertEquals("badr@example.com", response.getEmail());
    assertEquals("0612345678", response.getPhone());
    assertEquals(Role.CLIENT, response.getRole());
    assertEquals(UserStatus.INACTIVE, response.getStatus());

    // Verify
    verify(userDAO, times(1)).findById(userId);
}
@Test 
void shouldReturnNullWhenUserDoesNotExist(){
        // Arrange
        Long userId = 999L; // Un ID d'utilisateur qui n'existe pas
        
        when(userDAO.findById(userId)).thenReturn(null);
        
        // Act
        UserResponse response = userService.getUserById(userId);
        
        // Assert
        assertNull(response); // Vérifie que la réponse est null lorsque l'utilisateur n'existe pas
        
        // Verify
        verify(userDAO, times(1)).findById(userId);
}


@Test
void shouldDeactivateUserSuccessfully() {

    // Arrange
    Long userId = 1L;

    User user = new User(
            userId,
            "Badr",
            "Rami",
            "badr@example.com",
            "hashedPassword",
            "0612345678",
            Role.CLIENT,
            UserStatus.ACTIVE,
            LocalDateTime.now(),
            null
    );

    when(userDAO.findById(userId)).thenReturn(user);
    when(userDAO.delete(userId)).thenReturn(true);

    // Act & Assert
    assertDoesNotThrow(() -> userService.deactivateUser(userId));

    // Verify
    verify(userDAO, times(1)).findById(userId);
    verify(userDAO, times(1)).delete(userId);
}
@Test 
void shouldRejectUnknownUserWhenDeactivating(){
        // Arrange
        Long userId = 999L; // Un ID d'utilisateur qui n'existe pas
        
        when(userDAO.findById(userId)).thenReturn(null);
        
        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> userService.deactivateUser(userId)
        );
        
        // Verify
        verify(userDAO, times(1)).findById(userId);
        verify(userDAO, never()).delete(any(Long.class));
}

@Test 
void shouldRejectBlockedUserWhenDeactivating(){
        
        // Arrange
        Long userId = 1L;

        User user = new User(
                userId,
                "Badr",
                "Rami",
                "badr@example.com",
                "hashedPassword",
                "0612345678",
                Role.CLIENT,
                UserStatus.BLOCKED,
                LocalDateTime.now(),
                null
        );

        when(userDAO.findById(userId)).thenReturn(user);

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> userService.deactivateUser(userId)
        );

        // Verify
        verify(userDAO, times(1)).findById(userId);
        verify(userDAO, never()).delete(any(Long.class));
}

@Test 
void shouldRejectAlreadyInactiveUserWhenDeactivating(){
        // Arrange
        Long userId = 1L;
        User user = new User(
                userId,
                "Badr",
                "Rami",
                "badr@example.com",
                "hashedPassword",
                "0612345678",
                Role.CLIENT,
                UserStatus.INACTIVE,
                LocalDateTime.now(),
                null
        );
        when(userDAO.findById(userId)).thenReturn(user);
        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> userService.deactivateUser(userId)
        );
        // Verify
        verify(userDAO, times(1)).findById(userId);
        verify(userDAO, never()).delete(any(Long.class));
}
@Test 
void shouldRejectDeactivationWhenDAODeleteFails(){
        // Arrange
        Long userId = 1L;
        User user = new User(
                userId,
                "Badr",
                "Rami",
                "badr@example.com",
                "hashedPassword",
                "0612345678",   
                Role.CLIENT,
                UserStatus.ACTIVE,
                LocalDateTime.now(),
                null
        );
        when(userDAO.findById(userId)).thenReturn(user);
        when(userDAO.delete(userId)).thenReturn(false);
        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> userService.deactivateUser(userId)
        );
        // Verify
        verify(userDAO, times(1)).findById(userId);
        verify(userDAO, times(1)).delete(userId);
}
@Test
void shouldUpdateUserSuccessfully() {
    // Arrange
    Long userId = 1L;

    User user = new User(
            userId,
            "Badr",
            "Rami",
            "badr@example.com",
            "hashedPassword",
            "0612345678",
            Role.CLIENT,
            UserStatus.ACTIVE,
            LocalDateTime.now(),
            null
    );

    UpdateUserRequest request = new UpdateUserRequest(
            "Mohamed",
            "Amrani",
            "mohamed@example.com",
            "0698765432"
    );

    when(userDAO.findById(userId)).thenReturn(user);

    when(userDAO.existsByEmailAndIdNot("mohamed@example.com", userId))
            .thenReturn(false);

    when(userDAO.update(user)).thenReturn(true);

    // Act
    UserResponse response = userService.updateUser(userId, request);

    // Assert
    assertNotNull(response);
    assertEquals("Mohamed", response.getFirstName());
    assertEquals("Amrani", response.getLastName());
    assertEquals("mohamed@example.com", response.getEmail());
    assertEquals("0698765432", response.getPhone());

    // Verify
    verify(userDAO).findById(userId);

    verify(userDAO).existsByEmailAndIdNot("mohamed@example.com", userId);

    verify(userDAO).update(user);
}
@Test
void shouldRejectNullRequest() {
    // Arrange
    Long userId = 1L;

    // Act & Assert
    assertThrows(
        IllegalArgumentException.class,
        () -> userService.updateUser(userId, null)
    );
    // Verify
    verify(userDAO, never()).findById(any(Long.class));
    verify(userDAO, never()).existsByEmailAndIdNot(any(String.class), any(Long.class));
    verify(userDAO, never()).update(any(User.class));
}
@Test 
void shouldRejectUnknownUserWhenUpdating(){
        // Arrange
        Long userId = 999L; // Un ID d'utilisateur qui n'existe pas
        UpdateUserRequest request = new UpdateUserRequest(
                "Mohamed",
                "Amrani",
                "mohamed@example.com",
                "0698765432"
        );
        when(userDAO.findById(userId)).thenReturn(null);
        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> userService.updateUser(userId, request)
        );
        // Verify
        verify(userDAO).findById(userId);

        verify(userDAO, never())
                .existsByEmailAndIdNot(any(String.class), any(Long.class));

        verify(userDAO, never()).update(any(User.class));
}
@Test
void shouldRejectNullFirstName() {
    // Arrange
    Long userId = 1L;

    User user = new User(
            userId,
            "Badr",
            "Rami",
            "badr@example.com",
            "hashedPassword",
            "0612345678",
            Role.CLIENT,
            UserStatus.ACTIVE,
            LocalDateTime.now(),
            null
    );

    UpdateUserRequest request = new UpdateUserRequest(
            null,
            "Amrani",
            "mohamed@example.com",
            "0698765432"
    );

    when(userDAO.findById(userId)).thenReturn(user);

    // Act & Assert
    assertThrows(
            IllegalArgumentException.class,
            () -> userService.updateUser(userId, request)
    );

    // Verify
    verify(userDAO).findById(userId);

    verify(userDAO, never())
            .existsByEmailAndIdNot(any(String.class), any(Long.class));

    verify(userDAO, never()).update(any(User.class));
}
}