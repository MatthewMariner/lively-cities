package com.matthewmariner.livelycities;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.LoggerFactory;

/**
 * The warnings a class logged while a test ran, so "it warns" can be asserted rather
 * than read off the console.
 *
 * <p>The degrade rules this plugin lives by have two halves — keep the citizen, and
 * say so — and only the first was ever checked. A degrade that stopped warning would
 * leave an author looking at a citizen standing still with nothing in the log to say
 * why, which is the "fails quietly" the whole validation design is against.
 *
 * <p>Attaches to the named classes' own loggers and detaches on {@link #close()}, so a
 * test uses it in a try-with-resources block and leaves nothing behind for the next.
 */
final class CapturedLog implements AutoCloseable
{
	private final List<Logger> loggers = new ArrayList<>();
	private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

	private CapturedLog()
	{
	}

	static CapturedLog of(Class<?>... types)
	{
		CapturedLog captured = new CapturedLog();
		captured.appender.start();
		for (Class<?> type : types)
		{
			Logger logger = (Logger) LoggerFactory.getLogger(type);
			logger.addAppender(captured.appender);
			captured.loggers.add(logger);
		}
		return captured;
	}

	/** @return every WARN line logged since this was opened or last cleared, formatted */
	List<String> warnings()
	{
		List<String> out = new ArrayList<>();
		for (ILoggingEvent event : appender.list)
		{
			if (event.getLevel() == Level.WARN)
			{
				out.add(event.getFormattedMessage());
			}
		}
		return out;
	}

	/** @return whether any WARN line contains {@code fragment} */
	boolean warned(String fragment)
	{
		for (String warning : warnings())
		{
			if (warning.contains(fragment))
			{
				return true;
			}
		}
		return false;
	}

	void clear()
	{
		appender.list.clear();
	}

	@Override
	public void close()
	{
		for (Logger logger : loggers)
		{
			logger.detachAppender(appender);
		}
		appender.stop();
	}
}
