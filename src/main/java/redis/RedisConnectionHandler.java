package redis;

import tcp.TcpConnectionHandler;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class RedisConnectionHandler implements TcpConnectionHandler {
    @Override
    public void handle(InputStream in, OutputStream out) throws IOException {
        // Use a byte buffer to minimize the number of syscalls taken to send the response.
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        buf.write("+PONG\r\n".getBytes(StandardCharsets.US_ASCII));
        out.write(buf.toByteArray());
        out.flush();
    }
}
