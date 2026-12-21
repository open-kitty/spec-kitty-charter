package ai.speckitty.charter.packs.infra.storage;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.util.List;
import org.slf4j.LoggerFactory;

/** The warnings {@link StorageRootLocations} logs while open. */
final class StorageLogCapture implements AutoCloseable {
    private final Logger logger = (Logger) LoggerFactory.getLogger(StorageRootLocations.class);
    private final ListAppender<ILoggingEvent> events = new ListAppender<>();

    StorageLogCapture() {
        events.start();
        logger.addAppender(events);
    }

    List<String> warnings() {
        return events.list.stream()
                .filter(event -> event.getLevel() == Level.WARN)
                .map(ILoggingEvent::getFormattedMessage)
                .toList();
    }

    @Override
    public void close() {
        logger.detachAppender(events);
    }
}
