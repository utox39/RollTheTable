package db;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class DatabaseConnectionPoolTest {
    @Test
    void releaseConnectionClosesNonNullConnection() throws Exception {
        Connection connection = mock(Connection.class);

        DatabaseConnectionPool.releaseConnection(connection);

        verify(connection).close();
    }

    @Test
    void releaseConnectionAcceptsNull() {
        assertDoesNotThrow(() -> DatabaseConnectionPool.releaseConnection(null));
    }

    @Test
    void releaseConnectionLogsCloseFailureInsteadOfPropagatingIt() throws Exception {
        Connection connection = mock(Connection.class);
        doThrow(new SQLException("close failed")).when(connection).close();

        assertDoesNotThrow(() -> DatabaseConnectionPool.releaseConnection(connection));
    }

    @Test
    void environmentValueUsesDefaultOnlyWhenMissingOrEmpty() {
        assertEquals("fallback", DatabaseConnectionPool.resolveEnvOrDefault(null, "fallback"));
        assertEquals("fallback", DatabaseConnectionPool.resolveEnvOrDefault("", "fallback"));
        assertEquals("configured", DatabaseConnectionPool.resolveEnvOrDefault("configured", "fallback"));
    }
}
