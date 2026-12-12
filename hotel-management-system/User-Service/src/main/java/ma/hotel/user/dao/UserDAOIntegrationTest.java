package ma.hotel.user.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import ma.hotel.user.config.DatabaseConnection;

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
}