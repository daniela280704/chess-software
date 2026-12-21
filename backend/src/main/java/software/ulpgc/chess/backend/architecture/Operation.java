package software.ulpgc.chess.backend.architecture;

/**
 * Generic operation contract (Adapter pattern to decouple HTTP input/output
 * from use cases, following the course architecture model).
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
