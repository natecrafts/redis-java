package redis;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import tcp.TcpConnectionHandler;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class RedisConnectionHandler implements TcpConnectionHandler {
    private static final Logger log = LoggerFactory.getLogger(RedisConnectionHandler.class);

    @Override
    public void handle(InputStream in, OutputStream out) throws IOException {
        BufferedInputStream bufIn = new BufferedInputStream(in);
        while (true) {
            List<String> args = parseRequest(bufIn);
            if (args == null) {
                break;
            }
            String cmd = args.getFirst();
            if (cmd == null) {
                throw new IOException("Command cannot be null.");
            }
            if (cmd.equals("PING")) {
                out.write("+PONG\r\n".getBytes(StandardCharsets.UTF_8));
            }
            if (cmd.equals("ECHO")) {
                String msg = args.get(1);
                out.write(getBulkString(msg));
            }
            out.flush();
        }
    }

    private List<String> parseRequest(BufferedInputStream in) throws IOException {
        // Note that in.read() blocks until at least one byte is available
        // and reads all of the available bytes or until the buffer is full,
        // although it only returns 1 byte here.
        // in.read() only returns -1 (EOF) if the stream is closed.
        int b = in.read();
        if (b == -1) {
            // Reached EOF as connection closed.
            return null;
        }
        if (b == '*') {
            return parseRespArray(in);
        }
        throw new IOException("Unexpected byte [" + b + "].");
    }

    private List<String> parseRespArray(InputStream in) throws IOException {
        ByteArrayOutputStream lenBuf = new ByteArrayOutputStream();
        int b;
        while (true) {
            b = in.read();
            if (b == '\r') {
                break;
            }
            if (b == -1) {
                throw new IOException("Unexpected EOF.");
            }
            lenBuf.write(b);
        }
        b = in.read();
        if (b != '\n') {
            throw new IOException("Want LF. Got " + (char) b + "(" + b + ").");
        }
        String arrLenStr = lenBuf.toString(StandardCharsets.UTF_8);
        int arrLen = Integer.parseInt(arrLenStr);
        List<String> arr = new ArrayList<>();
        for (int i = 0; i < arrLen; i++) {
            arr.add(parseBulkString(in));
        }
        return arr;
    }

    private String parseBulkString(InputStream in) throws IOException {
        int b = in.read();
        if (b == -1) {
            throw new IOException("Wanted '$', got EOF while parsing bulk string.");
        }
        if (b != '$') {
            throw new IOException("Wanted '$', got [" + b + "] while parsing bulk string.");
        }
        byte[] line = parseLine(in);
        int len = Integer.parseInt(new String(line));
        byte[] data = in.readNBytes(len);
        if (data.length < len) {
            throw new IOException("Wanted " + len + " byte(s), got " + data.length + " byte(s).");
        }
        parseCrlf(in);
        return new String(data);
    }

    private void parseCrlf(InputStream in) throws IOException {
        int b = in.read();
        if (b != '\r') {
            throw new IOException("Wanted CR, got byte [" + b + "]");
        }
        b = in.read();
        if (b != '\n') {
            throw new IOException("Wanted LF, got byte [" + b + "]");
        }
    }

    private byte[] parseLine(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        while (true) {
            int b = in.read();
            if (b == -1) {
                throw new IOException("Unexpected EOF.");
            }
            if (b == '\r') {
                int next = in.read();
                if (next != '\n') {
                    throw new IOException("Want LF. Got " + (char) b + "(" + b + ").");
                }
                break;
            }
            buf.write(b);
        }
        return buf.toByteArray();
    }

    private byte[] getBulkString(String s) {
        return ("$" + s.length() + "\r\n" + s + "\r\n").getBytes(StandardCharsets.UTF_8);
    }
}
