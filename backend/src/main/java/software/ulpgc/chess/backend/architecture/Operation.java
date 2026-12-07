package software.ulpgc.chess.backend.architecture;

/**
 * Contrato genérico de operación (Patrón Adapter para desacoplar la entrada/salida HTTP
 * de los casos de uso, siguiendo el modelo de arquitectura de la asignatura).
 */
public interface Operation {

    Output execute(Input input);

    interface Input {
        String pathParam(String key);

        String queryParam(String key);

        String body();
    }

    interface Output {
        int status();

        String contentType();

        byte[] result();

        static Output json(int status, String jsonBody) {
            return new Output() {
                @Override
                public int status() {
                    return status;
                }

                @Override
                public String contentType() {
                    return "application/json; charset=utf-8";
                }

                @Override
                public byte[] result() {
                    return jsonBody.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                }
            };
        }
    }
}
