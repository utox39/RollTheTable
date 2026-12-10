package util;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServerLoggerTest {
    @Test
    void loggingHelpersUseTheirCorrespondingLevelsAndIncludeContext() {
        List<LogRecord> records = new ArrayList<>();
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                records.add(record);
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        };
        ServerLogger.logger.addHandler(handler);
        try {
            ServerLogger.severe("Example", "failure");
            ServerLogger.warning("Example", "caution");
            ServerLogger.info("Example", "ready");
        } finally {
            ServerLogger.logger.removeHandler(handler);
        }

        assertEquals(3, records.size());
        assertEquals(Level.SEVERE, records.get(0).getLevel());
        assertEquals(Level.WARNING, records.get(1).getLevel());
        assertEquals(Level.INFO, records.get(2).getLevel());
        assertEquals("[{0}] {1}", records.get(0).getMessage());
        assertEquals("Example", records.get(0).getParameters()[0]);
        assertEquals("failure", records.get(0).getParameters()[1]);
    }
}
