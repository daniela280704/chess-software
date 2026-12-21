package software.ulpgc.chess.backend.infrastructure.adapters.http;

import io.javalin.http.Context;
import software.ulpgc.chess.backend.architecture.Operation;

/**
 * Adapter pattern (faithful to the design covered in class): translates Javalin's
 * {@link Context} into the framework-independent {@link Operation.Input} abstraction.
 */
public class JavalinContextInput implements Operation.Input {

    private final Context context;

    public JavalinContextInput(Context context) {
        this.context = context;
    }

    @Override
    public String pathParam(String key) {
        try {
            return context.pathParam(key);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public String queryParam(String key) {
        return context.queryParam(key);
    }

    @Override
    public String body() {
        return context.body();
    }
}
