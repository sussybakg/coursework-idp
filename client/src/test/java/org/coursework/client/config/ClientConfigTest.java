package org.coursework.client.config;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ClientConfigTest {
    @TempDir Path directory;

    @Test
    void createsClientConfigurationWithOnlyFourSettings() throws Exception {
        var env = directory.resolve(".env");
        ClientConfig.loadFrom(env);
        assertEquals("SERVER_ADDRESS=localhost\nSERVER_PORT=6666\nCONNECT_TIMEOUT=3000\nREAD_TIMEOUT=300000\n",
                Files.readString(env));
    }

    @Test
    void preservesExistingConfigurationExactly() throws Exception {
        var env = directory.resolve(".env");
        String contents = "# custom settings\nSERVER_ADDRESS=192.0.2.1\nSERVER_PORT=7777\n";
        Files.writeString(env, contents);
        ClientConfig.loadFrom(env);
        assertEquals(contents, Files.readString(env));
    }

    @Test
    void resolvesEnvInSeparateUserDirectory() {
        assertEquals(Path.of(System.getProperty("user.home"), ".idp-client", ".env").toAbsolutePath().normalize(), ClientConfig.envPath());
    }

    @Test
    void reportsDirectoryConflict() throws Exception {
        var env = Files.createDirectory(directory.resolve(".env"));
        assertThrows(IllegalStateException.class, () -> ClientConfig.loadFrom(env));
    }
}
