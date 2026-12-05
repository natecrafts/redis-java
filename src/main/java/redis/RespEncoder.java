package redis;

import java.util.List;

public class RespEncoder {
    // https://redis.io/docs/latest/develop/reference/protocol-spec/#resp-protocol-description
    private static final String CRLF = "\r\n";

    public static String simpleString(String value) {
        return "+" + value + CRLF;
    }

    public static String simpleError(String value) {
        return "-" + value + CRLF;
    }

    public static String bulkString(String value) {
        if (value == null) {
            return "$-1\r\n";
        }
        return "$" + value.length() + "\r\n" + value + "\r\n";
    }

    public static String array(List<String> arr) {
        StringBuilder sb = new StringBuilder();
        sb.append('*').append(arr.size()).append(CRLF);
        for (String element : arr) {
            sb.append(bulkString(element));
        }
        return sb.toString();
    }
}
