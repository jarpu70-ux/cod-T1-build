import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

public final class CompileAndRun {
    public static void main(String[] args) throws Exception {
        Path output = Files.createTempDirectory("cod-core-classes");
        List<String> compilerArgs = new ArrayList<>();
        compilerArgs.add("-d");
        compilerArgs.add(output.toString());
        compilerArgs.addAll(Arrays.asList(args));
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IllegalStateException("Java compiler unavailable");
        int status = compiler.run(null, System.out, System.err, compilerArgs.toArray(new String[0]));
        if (status != 0) throw new IllegalStateException("Compilation failed: " + status);
        try (URLClassLoader loader = new URLClassLoader(new URL[]{output.toUri().toURL()})) {
            Class<?> test = Class.forName("mx.jorge.codt1.CoreTest", true, loader);
            Method main = test.getMethod("main", String[].class);
            main.invoke(null, (Object) new String[0]);
        }
    }
}
