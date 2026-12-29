package quasar;

import java.io.IOException;

public final class Main {
    private Main() {}

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        ApiServer server = new ApiServer(port);
        server.start();
        System.out.println("Listening on port " + server.port());
    }
}
