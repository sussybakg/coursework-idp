package org.coursework.network.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.coursework.network.dispatch.RequestDispatcher;
import org.junit.jupiter.api.Test;

class ServerTest {
	@Test
	void bindFailureIsReportedAndResourcesCloseOnlyOnce() throws Exception {
		var closed = new AtomicInteger();
		try (var occupied = new ServerSocket(0)) {
			var server = new Server(occupied.getLocalPort(), 1, 1000, mock(RequestDispatcher.class), List.of(closed::incrementAndGet));
			try {
				assertThrows(UncheckedIOException.class, server::serve);
			} finally {
				server.shutdown();
				server.shutdown();
			}
			assertEquals(1, closed.get());
		}
	}
}
