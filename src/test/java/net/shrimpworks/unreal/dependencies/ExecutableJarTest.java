package net.shrimpworks.unreal.dependencies;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Regression test for issue #1: {@code java -jar build/libs/package-dependency-*.jar}
 * threw {@code NoClassDefFoundError: net/shrimpworks/unreal/packages/Package}
 * because the plain {@code jar} task did not bundle the
 * {@code unreal-package-lib} runtime dependency.
 *
 * The {@code test} task depends on {@code jar} (see build.gradle), so the
 * jar inspected here is the one produced by the current build.
 */
public class ExecutableJarTest {

	@Test
	public void jarIsSelfContainedAndExecutable() throws IOException {
		Path libsDir = Path.of("build", "libs");
		List<Path> jars;
		try (Stream<Path> entries = Files.list(libsDir)) {
			// The plain `jar` task output; `execJar` (if also built) uses an
			// `-exec` classifier and is covered by the same bundling logic.
			jars = entries.filter(p -> p.getFileName().toString().endsWith(".jar")
					&& !p.getFileName().toString().contains("-exec.")).toList();
		}
		assertEquals(1, jars.size(), "expected exactly one non-exec jar in build/libs, got: " + jars);

		try (JarFile jar = new JarFile(jars.getFirst().toFile())) {
			assertEquals("net.shrimpworks.unreal.dependencies.Main",
					jar.getManifest().getMainAttributes().getValue("Main-Class"),
					"jar manifest must declare Main-Class so it can be run with java -jar");
			assertNotNull(jar.getJarEntry("net/shrimpworks/unreal/packages/Package.class"),
					"jar must bundle the unreal-package-lib dependency (issue #1)");
			assertNotNull(jar.getJarEntry("net/shrimpworks/unreal/dependencies/Main.class"));
		}
	}
}
