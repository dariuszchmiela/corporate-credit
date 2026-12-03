package pl.dchmiela.corporatecredit.ops;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DocsBundleTest {

    private static final Path SCRIPT = Path.of("..", "scripts", "build-docs-bundle.sh");
    private static final Path BUNDLE = Path.of("..", "docs", "notebooklm", "corporate-credit-full.md");
    private static final String SHELL = "bash";
    private static final String REGENERATE_COMMAND = "scripts/build-docs-bundle.sh";
    private static final String GENERATED_FILE = "bundle.md";
    private static final long TIMEOUT_SECONDS = 30;

    @TempDir
    private Path tempDir;

    @Test
    void committedBundleMatchesTheCurrentDocs() throws Exception {
        Path generated = tempDir.resolve(GENERATED_FILE);

        runScript(generated);

        assertThat(Files.readString(BUNDLE, StandardCharsets.UTF_8))
                .as("docs/notebooklm/corporate-credit-full.md is out of date, regenerate it with: %s", REGENERATE_COMMAND)
                .isEqualTo(Files.readString(generated, StandardCharsets.UTF_8));
    }

    private void runScript(Path output) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(SHELL, SCRIPT.toString(), output.toString())
                .redirectErrorStream(true)
                .start();
        boolean finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        assertThat(finished).isTrue();
        assertThat(process.exitValue()).isZero();
    }
}
