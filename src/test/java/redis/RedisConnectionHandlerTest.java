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
import java.util.List;

public class RedisConnectionHandlerTest {
    private static final List<Arguments> HANDLE_REQUEST_CASES =
            List.of(
                    Arguments.of("Single PING command", "*1\r\n$4\r\nPING\r\n", "+PONG\r\n"),
                    Arguments.of(
                            "Multiple PING commands",
                            "*1\r\n$4\r\nPING\r\n*1\r\n$4\r\nPING\r\n",
                            "+PONG\r\n+PONG\r\n"),
                    Arguments.of(
                            "ECHO command", "*2\r\n$4\r\nECHO\r\n$3\r\nhey\r\n", "$3\r\nhey\r\n"));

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
}
