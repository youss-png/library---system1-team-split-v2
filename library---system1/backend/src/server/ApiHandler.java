package server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import model.Loan;
import model.User;
import service.ApiException;
import service.AuthService;
import service.LibraryService;
import util.Json;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * REST API under /api. Request bodies are form-encoded; responses are JSON.
 *
 *   Public:  POST /api/auth/login   POST /api/auth/register
 *   Logged in (any user):
 *            GET  /api/auth/me      POST /api/auth/logout     POST /api/auth/password
 *            GET  /api/books        GET  /api/loans  (a user only sees their own)
 *            POST /api/loans        (a user can only borrow for themselves)
 *            POST /api/loans/{id}/return  (a user can only return their own)
 *   Admin only:
 *            GET  /api/stats
 *            POST/PUT/DELETE /api/books...
 *            everything under /api/members
 *            GET /api/loans shows all loans, POST /api/loans can lend to any member
 */
public class ApiHandler implements HttpHandler {
    private static final String COOKIE_NAME = "session";
    private static final Set<String> ALLOWED_ORIGINS = readAllowedOrigins();

    private final LibraryService service;
    private final AuthService auth;

    public ApiHandler(LibraryService service, AuthService auth) {
        this.service = service;
        this.auth = auth;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        applyCors(ex);
        String method = ex.getRequestMethod();
        if (method.equalsIgnoreCase("OPTIONS")) {
            ex.sendResponseHeaders(204, -1);
            ex.close();
            return;
        }
        try {
            String path = ex.getRequestURI().getPath().substring("/api".length());
            String[] seg = Arrays.stream(path.split("/")).filter(s -> !s.isEmpty()).toArray(String[]::new);

            Map<String, String> params = new HashMap<>();
            parseForm(ex.getRequestURI().getRawQuery(), params);
            parseForm(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8), params);

            String token = readToken(ex);
            User user = auth.userForToken(token);

            String json;
            if (seg.length > 0 && seg[0].equals("auth")) {
                json = authRoutes(ex, method, seg, params, user, token);
            } else {
                if (user == null) throw ApiException.unauthorized("Please log in first");
                json = route(method, seg, params, user);
            }
            send(ex, 200, json);
        } catch (ApiException e) {
            send(ex, e.getStatus(), Json.error(e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, Json.error("Something went wrong on the server"));
        }
    }

    // ---------- Auth ----------

    private String authRoutes(HttpExchange ex, String method, String[] seg, Map<String, String> p, User user, String token) {
        String action = seg.length == 2 ? seg[1] : "";
        boolean post = method.equals("POST");

        if (action.equals("login") && post) {
            String newToken = auth.login(text(p, "username"), p.get("password"));
            ex.getResponseHeaders().add("Set-Cookie", COOKIE_NAME + "=" + newToken + "; Path=/; HttpOnly; SameSite=Lax");
            String userJson = JsonViews.user(auth.userForToken(newToken), service);
            return userJson.substring(0, userJson.length() - 1) + ",\"token\":" + Json.str(newToken) + "}";
        }
        if (action.equals("register") && post) {
            auth.register(text(p, "fullName"), text(p, "email"), text(p, "username"), p.get("password"));
            return Json.ok();
        }
        if (action.equals("logout") && post) {
            auth.logout(token);
            ex.getResponseHeaders().add("Set-Cookie", COOKIE_NAME + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
            return Json.ok();
        }
        if (action.equals("me") && method.equals("GET")) {
            if (user == null) throw ApiException.unauthorized("Not logged in");
            return JsonViews.user(user, service);
        }
        if (action.equals("password") && post) {
            if (user == null) throw ApiException.unauthorized("Please log in first");
            auth.changePassword(user, p.get("currentPassword"), p.get("newPassword"));
            return Json.ok();
        }
        throw ApiException.notFound("Unknown endpoint");
    }

    private static void requireAdmin(User user) {
        if (!user.isAdmin()) throw ApiException.forbidden("Only the admin can do this");
    }

    // ---------- Routing ----------

    private String route(String method, String[] seg, Map<String, String> p, User user) {
        if (seg.length == 0) throw ApiException.notFound("Unknown endpoint");
        switch (seg[0]) {
            case "stats":
                requireAdmin(user);
                return JsonViews.stats(service.stats());
            case "books":
                if (!method.equals("GET")) requireAdmin(user);   // everyone can look, only the admin can change
                return books(method, seg, p);
            case "members":
                requireAdmin(user);
                return members(method, seg, p);
            case "loans":
                return loans(method, seg, p, user);
            default:
                throw ApiException.notFound("Unknown endpoint");
        }
    }

    private String books(String method, String[] seg, Map<String, String> p) {
        if (seg.length == 1 && method.equals("GET")) {
            return JsonViews.books(service.searchBooks(p.get("q")), service);
        }
        if (seg.length == 1 && method.equals("POST")) {
            return JsonViews.book(service.addBook(text(p, "title"), text(p, "author"), text(p, "category"),
                    number(p, "year", "Year", 0), number(p, "copies", "Copies", 1)), service);
        }
        if (seg.length == 2 && method.equals("PUT")) {
            return JsonViews.book(service.updateBook(id(seg[1]), text(p, "title"), text(p, "author"), text(p, "category"),
                    number(p, "year", "Year", 0), number(p, "copies", "Copies", 1)), service);
        }
        if (seg.length == 2 && method.equals("DELETE")) {
            service.deleteBook(id(seg[1]));
            return Json.ok();
        }
        throw ApiException.notFound("Unknown endpoint");
    }

    private String members(String method, String[] seg, Map<String, String> p) {
        if (seg.length == 1 && method.equals("GET")) return JsonViews.members(service.listMembers(), service);
        if (seg.length == 1 && method.equals("POST")) {
            return JsonViews.member(service.addMember(text(p, "name"), text(p, "email"), text(p, "phone")), service);
        }
        if (seg.length == 2 && method.equals("PUT")) {
            return JsonViews.member(service.updateMember(id(seg[1]), text(p, "name"), text(p, "email"), text(p, "phone")), service);
        }
        if (seg.length == 2 && method.equals("DELETE")) {
            int memberId = id(seg[1]);
            service.deleteMember(memberId);
            auth.deleteByMemberId(memberId);   // their login account goes with them
            return Json.ok();
        }
        throw ApiException.notFound("Unknown endpoint");
    }

    private String loans(String method, String[] seg, Map<String, String> p, User user) {
        if (seg.length == 1 && method.equals("GET")) {
            return JsonViews.loans(user.isAdmin() ? service.listLoans() : service.listLoansForMember(user.getMemberId()), service);
        }
        if (seg.length == 1 && method.equals("POST")) {
            int memberId = user.isAdmin() ? number(p, "memberId", "Member", -1) : user.getMemberId();
            return JsonViews.loan(service.borrow(number(p, "bookId", "Book", -1), memberId,
                    number(p, "days", "Loan period", 14)), service);
        }
        if (seg.length == 3 && seg[2].equals("return") && method.equals("POST")) {
            int loanId = id(seg[1]);
            Loan loan = service.findLoan(loanId).orElseThrow(() -> ApiException.notFound("Loan not found"));
            if (!user.isAdmin() && loan.getMemberId() != user.getMemberId()) {
                throw ApiException.forbidden("This isn't your loan");
            }
            return JsonViews.loan(service.returnBook(loanId), service);
        }
        throw ApiException.notFound("Unknown endpoint");
    }

    // ---------- Helpers ----------

    private static String readToken(HttpExchange ex) {
        String authHeader = ex.getRequestHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = authHeader.substring(7).trim();
            if (!token.isEmpty()) return token;
        }
        return readCookie(ex);
    }

    private static String readCookie(HttpExchange ex) {
        String header = ex.getRequestHeaders().getFirst("Cookie");
        if (header == null) return null;
        for (String part : header.split(";")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length == 2 && kv[0].equals(COOKIE_NAME)) return kv[1];
        }
        return null;
    }

    private static Set<String> readAllowedOrigins() {
        String env = System.getenv("LIBRARY_ALLOWED_ORIGINS");
        if (env == null || env.isBlank()) return Set.of();
        Set<String> set = new HashSet<>();
        for (String origin : env.split(",")) {
            String trimmed = origin.trim();
            if (!trimmed.isEmpty()) set.add(trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed);
        }
        return set;
    }

    private static boolean isAllowedOrigin(String origin) {
        if (origin == null || origin.isBlank()) return false;
        String clean = origin.endsWith("/") ? origin.substring(0, origin.length() - 1) : origin;
        if (ALLOWED_ORIGINS.contains("*") || ALLOWED_ORIGINS.contains(clean)) return true;
        if (!ALLOWED_ORIGINS.isEmpty()) return false;
        // Default: allow GitHub Pages for this repo and local dev servers
        return clean.equals("https://youss-png.github.io")
                || clean.startsWith("http://localhost:")
                || clean.startsWith("http://127.0.0.1:")
                || clean.equals("http://localhost")
                || clean.equals("http://127.0.0.1");
    }

    private static void applyCors(HttpExchange ex) {
        String origin = ex.getRequestHeaders().getFirst("Origin");
        if (!isAllowedOrigin(origin)) return;
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", origin);
        ex.getResponseHeaders().set("Vary", "Origin");
        ex.getResponseHeaders().set("Access-Control-Allow-Credentials", "true");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private static String text(Map<String, String> p, String key) {
        String v = p.get(key);
        return v == null ? "" : v.trim();
    }

    private static int number(Map<String, String> p, String key, String label, int fallback) {
        String v = text(p, key);
        if (v.isEmpty()) return fallback;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw ApiException.badRequest(label + " must be a number");
        }
    }

    private static int id(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("Invalid id");
        }
    }

    private static void parseForm(String raw, Map<String, String> out) {
        if (raw == null || raw.isEmpty()) return;
        for (String pair : raw.split("&")) {
            if (pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            String k = eq < 0 ? pair : pair.substring(0, eq);
            String v = eq < 0 ? "" : pair.substring(eq + 1);
            out.put(URLDecoder.decode(k, StandardCharsets.UTF_8), URLDecoder.decode(v, StandardCharsets.UTF_8));
        }
    }

    private static void send(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}