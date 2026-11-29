import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import picocli.CommandLine;

class MainTest {
    @Test
    void shouldParsePortArgument() {
        int expectedPort = 8080;
        CommandLine cli = new CommandLine(new Main());
        cli.parseArgs("--port", Integer.toString(expectedPort));

        int portValue = cli.getCommandSpec().findOption("--port").getValue();
        assertEquals(expectedPort, portValue);
    }
}
