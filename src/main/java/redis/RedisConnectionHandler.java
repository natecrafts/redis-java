package redis;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import tcp.TcpConnectionHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class RedisConnectionHandler implements TcpConnectionHandler {
    private static final Logger log = LoggerFactory.getLogger(RedisConnectionHandler.class);

    @Override
    public void handle(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[1024];
        int len;
        while ((len = in.read(buf)) != -1) {
            // Note that in.read(buf) blocks until at least one byte is available
            // and reads all of the available bytes up to buf.length bytes.
            out.write("+PONG\r\n".getBytes(StandardCharsets.US_ASCII));
            out.flush();
        }
    }
}
