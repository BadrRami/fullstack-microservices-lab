// package ma.hotel.user.config;

// import java.sql.Connection;
// import java.sql.DriverManager;
// import java.sql.SQLException;

// public class DatabaseConnection {

//     private static final String URL =
//             "jdbc:postgresql://localhost:5432/user_db";

//     private static final String USER = "postgres";

//     private static final String PASSWORD = "badrrami";

//     public static Connection getConnection() throws SQLException {
//         return DriverManager.getConnection(URL, USER, PASSWORD);
//     }
// }


package ma.hotel.user.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String USER = "postgres";
    private static final String PASSWORD = System.getenv("DB_PASSWORD");

    public static Connection getConnection() throws SQLException {

        String url = System.getProperty(
                "db.url",
                "jdbc:postgresql://localhost:5432/user_db"
        );

        if (PASSWORD == null) {
            throw new IllegalStateException(
                    "La variable d'environnement DB_PASSWORD n'est pas configurée."
            );
        }

        return DriverManager.getConnection(url, USER, PASSWORD);
    }
}
