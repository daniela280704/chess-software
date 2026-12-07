package software.ulpgc.chess.backend.infrastructure.adapters.http;

import io.javalin.http.Context;
import software.ulpgc.chess.backend.architecture.Operation;

/**
 * Patrón Adapter (fiel al diseño visto en clase): traduce el {@link Context}
 * de Javalin a la abstracción independiente {@link Operation.Input}.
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
