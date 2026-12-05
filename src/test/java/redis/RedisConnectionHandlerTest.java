package redis;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.FieldSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

public class RedisConnectionHandlerTest {
    private static final List<Arguments> HANDLE_REQUEST_CASES =
            List.of(
                    Arguments.of("PING", "*1\r\n$4\r\nPING\r\n", "+PONG\r\n"),
                    Arguments.of(
                            "Multiple PINGs",
                            "*1\r\n$4\r\nPING\r\n*1\r\n$4\r\nPING\r\n",
                            "+PONG\r\n+PONG\r\n"),
                    Arguments.of("ECHO", "*2\r\n$4\r\nECHO\r\n$3\r\nhey\r\n", "$3\r\nhey\r\n"),
                    Arguments.of(
                            "GET a non-existent key",
                            "*2\r\n$3\r\nGET\r\n$3\r\nhey\r\n",
                            // null bulk string
                            "$-1\r\n"),
                    Arguments.of(
                            "SET",
                            "*3\r\n$3\r\nSET\r\n$3\r\nhey\r\n$5\r\nhello\r\n",
                            // null bulk string
                            "+OK\r\n"),
                    Arguments.of(
                            "SET then GET",
                            "*3\r\n$3\r\nSET\r\n$3\r\nhey\r\n$5\r\nhello\r\n"
                                    + "*2\r\n$3\r\nGET\r\n$3\r\nhey\r\n",
                            "+OK\r\n$5\r\nhello\r\n"));

    @ParameterizedTest(name = "{0}")
    @FieldSource("HANDLE_REQUEST_CASES")
    void shouldHandleRequest(String caseName, String rawRequest, String expectedResponse)
            throws IOException {
        final Charset charset = StandardCharsets.UTF_8;
        byte[] request = rawRequest.getBytes(charset);
        ByteArrayInputStream in = new ByteArrayInputStream(request);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        RedisConnectionHandler connectionHandler = new RedisConnectionHandler();
        connectionHandler.handle(in, out);

        assertEquals(expectedResponse, out.toString(charset));
    }

    private static final class MutableClock extends Clock {
        private long currentTimeMillis;

        MutableClock(long initialTimeMillis) {
            this.currentTimeMillis = initialTimeMillis;
        }

        void advanceMillis(long millis) {
            this.currentTimeMillis += millis;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return Instant.ofEpochMilli(currentTimeMillis);
        }

        @Override
        public long millis() {
            return currentTimeMillis;
        }
    }

    private static final List<Arguments> HANDLE_SET_CASES =
            List.of(
                    Arguments.of(
                            "SET without expiry",
                            RespEncoder.array(List.of("SET", "hey", "hello")),
                            RespEncoder.array(List.of("GET", "hey")),
                            10_000L,
                            RespEncoder.bulkString("hello")),
                    Arguments.of(
                            "SET with PX, not yet expired",
                            RespEncoder.array(List.of("SET", "hey", "hello", "PX", "100")),
                            RespEncoder.array(List.of("GET", "hey")),
                            99L,
                            RespEncoder.bulkString("hello")),
                    Arguments.of(
                            "SET with PX, expired at boundary",
                            RespEncoder.array(List.of("SET", "hey", "hello", "PX", "100")),
                            RespEncoder.array(List.of("GET", "hey")),
                            100L,
                            RespEncoder.bulkString(null)),
                    Arguments.of(
                            "SET with EX, not yet expired",
                            RespEncoder.array(List.of("SET", "hey", "hello", "EX", "2")),
                            RespEncoder.array(List.of("GET", "hey")),
                            1_999L,
                            RespEncoder.bulkString("hello")),
                    Arguments.of(
                            "SET with EX, expired",
                            RespEncoder.array(List.of("SET", "hey", "hello", "EX", "2")),
                            RespEncoder.array(List.of("GET", "hey")),
                            2_000L,
                            RespEncoder.bulkString(null)));

    @ParameterizedTest(name = "{0}")
    @FieldSource("HANDLE_SET_CASES")
    void shouldHandleSetCommand(
            String caseName,
            String setRequest,
            String getRequest,
            long elapsedMillis,
            String expectedGetResponse)
            throws IOException {
        final Charset charset = StandardCharsets.UTF_8;
        MutableClock clock = new MutableClock(1_000_000L);
        RedisConnectionHandler connectionHandler = new RedisConnectionHandler(clock);

        ByteArrayOutputStream setOut = new ByteArrayOutputStream();
        connectionHandler.handle(new ByteArrayInputStream(setRequest.getBytes(charset)), setOut);
        assertEquals(RespEncoder.simpleString("OK"), setOut.toString(charset));

        clock.advanceMillis(elapsedMillis);

        ByteArrayOutputStream getOut = new ByteArrayOutputStream();
        connectionHandler.handle(new ByteArrayInputStream(getRequest.getBytes(charset)), getOut);
        assertEquals(expectedGetResponse, getOut.toString(charset));
    }
}
