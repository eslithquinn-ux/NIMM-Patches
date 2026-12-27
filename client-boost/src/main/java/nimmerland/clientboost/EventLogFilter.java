package nimmerland.clientboost;

import java.util.Arrays;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.filter.AbstractFilter;
import org.apache.logging.log4j.core.filter.CompositeFilter;
import org.apache.logging.log4j.message.Message;

/**
 * NeoForge writes a trace message for every event that it hands to a mod. Its log settings let all of them
 * through, because they carry a marker, and only the log files drop them, after each message was put together.
 * With hundreds of mods that adds up. This filter refuses these messages at the start.
 */
final class EventLogFilter extends AbstractFilter {
    private final Logger events;

    private EventLogFilter(Logger events) {
        this.events = events;
    }

    static void install() {
        // Somebody who asks for trace messages in the log gets them.
        for (var output : new String[] {"debugFile", "file", "console"}) {
            var level = System.getProperty("forge.logging." + output + ".level");
            if (Level.toLevel(level, Level.INFO).isLessSpecificThan(Level.TRACE)) return;
        }
        try {
            var context = (LoggerContext) LogManager.getContext(false);
            // The loader sets its own log settings later, and some mods change them again.
            context.addPropertyChangeListener(change -> {
                if (LoggerContext.PROPERTY_CONFIG.equals(change.getPropertyName())) addTo(context);
            });
            addTo(context);
        } catch (RuntimeException | LinkageError e) {
            FixList.LOG.warn("event-log does nothing, because the log system is a different one", e);
        }
    }

    /** It has to come first: the filter that is there already answers for every marked message. */
    private static void addTo(LoggerContext context) {
        var settings = context.getConfiguration();
        var present = settings.getFilter();
        if (contains(present)) return;
        var added = new EventLogFilter(context.getLogger("net.neoforged.fml.ModContainer"));
        added.start();
        settings.removeFilter(present);
        settings.addFilter(CompositeFilter.createFilters(new Filter[] {added}).addFilter(present));
    }

    private static boolean contains(Filter filter) {
        if (filter instanceof CompositeFilter all) {
            return Arrays.stream(all.getFiltersArray()).anyMatch(EventLogFilter::contains);
        }
        return filter instanceof EventLogFilter;
    }

    private Result check(Logger logger, Level level) {
        return logger == events && level == Level.TRACE ? Result.DENY : Result.NEUTRAL;
    }

    @Override
    public Result filter(Logger logger, Level level, Marker marker, String text, Object... values) {
        return check(logger, level);
    }

    @Override
    public Result filter(Logger logger, Level level, Marker marker, String text, Object a) {
        return check(logger, level);
    }

    @Override
    public Result filter(Logger logger, Level level, Marker marker, String text, Object a, Object b) {
        return check(logger, level);
    }

    @Override
    public Result filter(Logger logger, Level level, Marker marker, String text, Object a, Object b, Object c) {
        return check(logger, level);
    }

    @Override
    public Result filter(Logger logger, Level level, Marker marker, Object text, Throwable error) {
        return check(logger, level);
    }

    @Override
    public Result filter(Logger logger, Level level, Marker marker, Message text, Throwable error) {
        return check(logger, level);
    }
}
