package jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import static jdbc.Jdbc.*;

public class synchronizeJdbc {
    static final Object monitor = new Object();

    public static void syncCreateTable (Connection connection) throws SQLException {
        synchronized (monitor){
            createTable(connection);
        }
    }

    public static boolean syncInsertToTable(Connection connection, Person person) throws SQLException {
        synchronized (monitor) {
            return  insertToTable(connection, person);
        }
    }

    public static List<Person> syncReadFromTable(Connection connection, int firstRow) throws SQLException {
        synchronized (monitor) {
            return  readFromTable(connection, firstRow);
        }
    }

    public static void syncDeleteFromTable(Connection connection, Person person) throws SQLException {
        synchronized (monitor) {
            deleteFromTable(connection, person);
        }
    }

    public static void syncUpdateRecordInTable(Connection connection, Person personForUpdate, Person personNew) throws SQLException {
        synchronized (monitor) {
            updateRecordInTable(connection, personForUpdate,personNew);
        }
    }
}
