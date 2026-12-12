package ma.hotel.user.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import ma.hotel.user.config.DatabaseConnection;


import static org.junit.jupiter.api.Assertions.*;

import java.sql.PreparedStatement;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;

import ma.hotel.user.dao.UserDAO;
import ma.hotel.user.model.User;
import ma.hotel.user.model.Role;
import ma.hotel.user.model.UserStatus;

class UserDAOIntegrationTest {

    @BeforeAll
    static void setUp() {
        System.setProperty(
            "db.url",
            "jdbc:postgresql://localhost:5432/user_db_test"
        );
    }

    @Test
    void shouldConnectToTestDatabase() throws Exception {

        try (Connection connection = DatabaseConnection.getConnection()) {

            assertNotNull(connection);

            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(
                     "SELECT current_database()"
                 )) {

                assertNotNull(resultSet.next());

                String databaseName = resultSet.getString(1);

                assertEquals("user_db_test", databaseName);
            }
        }
    }
    @Test
    void shouldSaveUserInDatabase() throws Exception {

        // Arrange
        UserDAO userDAO = new UserDAO();

        User user = new User(
            null,
            "Badr",
            "Rami",
            "integration.test@example.com",
            "hashedPassword",
            "0612345678",
            Role.CLIENT,
            UserStatus.ACTIVE,
            LocalDateTime.now(),
            null
        );
        // Act
        userDAO.save(user);
        // Assert
        assertNotNull(user.getId(), "L'identifiant doit être généré");

        try(Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(
                "SELECT * FROM users WHERE id = ?"
            )){
                statement.setLong(1, user.getId());
                try(ResultSet resultSet = statement.executeQuery()){
                    assertTrue(resultSet.next(), "L'utilisateur doit exister");

                assertEquals("Badr", resultSet.getString("first_name"));
                assertEquals("Rami", resultSet.getString("last_name"));
                assertEquals(
                    "integration.test@example.com",
                    resultSet.getString("email")
                );
                }
        }
    }
    @AfterEach
    void cleanDatabase() throws Exception {

        try (Connection connection = DatabaseConnection.getConnection();
            Statement statement = connection.createStatement()) {

            statement.executeUpdate(
                "DELETE FROM users WHERE email = 'integration.test@example.com'"
            );
        }
    }
}