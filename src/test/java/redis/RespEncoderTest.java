package redis;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.FieldSource;

import java.util.Arrays;
import java.util.List;

public class RespEncoderTest {
    @Test
    void shouldEncodeSimpleString() {
        assertEquals("+OK\r\n", RespEncoder.simpleString("OK"));
    }

    @Test
    void shouldEncodeSimpleError() {
        assertEquals("-ERROR\r\n", RespEncoder.simpleError("ERROR"));
    }

    private static final List<Arguments> BULK_STRING_CASES =
            List.of(
                    Arguments.of("null", null, "$-1\r\n"),
                    Arguments.of("Length 4", "PING", "$4\r\nPING\r\n"),
                    Arguments.of("Length 5", "HOWDY", "$5\r\nHOWDY\r\n"));

    @ParameterizedTest(name = "{0}")
    @FieldSource("BULK_STRING_CASES")
    void shouldEncodeBulkString(String caseName, String input, String output) {
        assertEquals(output, RespEncoder.bulkString(input));
    }

    private static final List<Arguments> ARRAY_CASES =
            List.of(
                    Arguments.of("Empty array", List.of(), "*0\r\n"),
                    Arguments.of("PING", List.of("PING"), "*1\r\n$4\r\nPING\r\n"),
                    Arguments.of(
                            "ECHO", List.of("ECHO", "hey"), "*2\r\n$4\r\nECHO\r\n$3\r\nhey\r\n"),
                    Arguments.of("GET", List.of("GET", "hey"), "*2\r\n$3\r\nGET\r\n$3\r\nhey\r\n"),
                    Arguments.of(
                            "SET",
                            List.of("SET", "hey", "hello"),
                            "*3\r\n$3\r\nSET\r\n$3\r\nhey\r\n$5\r\nhello\r\n"),
                    Arguments.of(
                            "With null element",
                            Arrays.asList("GET", null),
                            "*2\r\n$3\r\nGET\r\n$-1\r\n"));

    @ParameterizedTest(name = "{0}")
    @FieldSource("ARRAY_CASES")
    void shouldEncodeArray(String caseName, List<String> input, String output) {
        assertEquals(output, RespEncoder.array(input));
    }
}
