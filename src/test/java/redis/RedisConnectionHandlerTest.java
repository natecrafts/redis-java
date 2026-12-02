package redis;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.FieldSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.SequenceInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class RedisConnectionHandlerTest {
    private static final List<Arguments> HANDLE_REQUEST_CASES =
            List.of(
                    Arguments.of(
                            // PING
                            "PING",
                            // request
                            "PING",
                            // response
                            "+PONG\r\n"));

    @ParameterizedTest(name = "{0}")
    @FieldSource("HANDLE_REQUEST_CASES")
    void shouldHandleRequest(String caseName, String rawRequest, String expectedResponse)
            throws IOException {
        byte[] request = rawRequest.getBytes(StandardCharsets.US_ASCII);
        ByteArrayInputStream in = new ByteArrayInputStream(request);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        RedisConnectionHandler connectionHandler = new RedisConnectionHandler();
        connectionHandler.handle(in, out);

        assertEquals(expectedResponse, out.toString(StandardCharsets.US_ASCII));
    }

    @Test
    void shouldHandleMultipleSequentialRequests() throws IOException {
        byte[] request = "*1\r\n$4\r\nPING\r\n".getBytes(StandardCharsets.US_ASCII);
        SequenceInputStream in =
                new SequenceInputStream(
                        new ByteArrayInputStream(request), new ByteArrayInputStream(request));
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        RedisConnectionHandler connectionHandler = new RedisConnectionHandler();
        connectionHandler.handle(in, out);

        assertEquals("+PONG\r\n+PONG\r\n", out.toString(StandardCharsets.US_ASCII));
    }
}
