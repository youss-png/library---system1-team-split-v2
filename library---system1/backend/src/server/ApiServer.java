// FILE:  backend/src/server/ApiServer.java
// OWNER: Member 1 (Team Lead: GitHub setup + backend core + login)
// WHAT IT DOES:
//   Creates the HTTP server on port 8080 and connects /api and the static files.

package server;

import com.sun.net.httpserver.HttpServer;
import service.AuthService;
import service.LibraryService;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.concurrent.Executors;

public class ApiServer {
    private final HttpServer server;

    public ApiServer(int port, LibraryService service, AuthService auth, Path frontendDir) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api", new ApiHandler(service, auth));
        server.createContext("/", new StaticHandler(frontendDir));
        server.setExecutor(Executors.newFixedThreadPool(8));
    }

    public void start() { server.start(); }
}
