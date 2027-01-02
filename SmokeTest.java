import java.net.*;
import java.net.http.*;
import java.time.LocalDate;
import java.util.concurrent.*;
import java.util.regex.*;

/** Start the app, then run: java SmokeTest.java   (use a local demo database: it adds data) */
public class SmokeTest {
    static final String BASE = "http://localhost:8080";
    static int passed, failed;

    static HttpClient client() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
    }

    static HttpResponse<String> call(HttpClient c, String method, String path, String body, String type) {
        try {
            var b = HttpRequest.newBuilder(URI.create(BASE + path))
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(body));
            if (body != null) b.header("Content-Type", type);
            return c.send(b.build(), HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            throw new RuntimeException("Request failed, is the app running? " + e);
        }
    }

    static HttpResponse<String> get(HttpClient c, String path) { return call(c, "GET", path, null, null); }

    static HttpResponse<String> post(HttpClient c, String path, String json) {
        return call(c, "POST", path, json, "application/json");
    }

    static int login(HttpClient c, String email, String password) {
        return call(c, "POST", "/api/auth/login",
                "email=" + URLEncoder.encode(email, java.nio.charset.StandardCharsets.UTF_8)
                        + "&password=" + URLEncoder.encode(password, java.nio.charset.StandardCharsets.UTF_8),
                "application/x-www-form-urlencoded").statusCode();
    }

    static void check(String name, int expected, int actual) {
        boolean ok = expected == actual;
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS " : "FAIL ") + name + " (expected " + expected + ", got " + actual + ")");
    }

    static void check(String name, boolean ok) { check(name, 1, ok ? 1 : 0); }

    static String id(String json) {
        Matcher m = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(json);
        if (!m.find()) throw new RuntimeException("No id in response: " + json);
        return m.group(1);
    }

    public static void main(String[] args) {
        var student = client(); var student2 = client(); var faculty = client();
        var lab = client(); var lab2 = client(); var admin = client(); var anon = client();
        String pw = "Password123!";

        System.out.println("-- Login and roles");
        check("student login", 200, login(student, "student1@univ.edu", pw));
        check("student2 login", 200, login(student2, "student2@univ.edu", pw));
        check("faculty login", 200, login(faculty, "faculty@univ.edu", pw));
        check("lab admin login", 200, login(lab, "labadmin@univ.edu", pw));
        login(lab2, "labadmin@univ.edu", pw);
        check("system admin login", 200, login(admin, "admin@univ.edu", pw));
        check("wrong password refused", 401, login(client(), "student1@univ.edu", "nope"));
        check("blocked user refused", 401, login(client(), "blocked@univ.edu", pw));
        check("anonymous refused", 401, get(anon, "/api/profile").statusCode());
        check("student cannot use admin API", 403, get(student, "/api/admin/users").statusCode());
        check("student cannot use lab API", 403, get(student, "/api/lab/reservations").statusCode());
        check("admin lists users", 200, get(admin, "/api/admin/users").statusCode());

        System.out.println("-- Registration");
        long n = System.currentTimeMillis() % 1_000_000_000L;
        String reg = "{\"fullName\":\"Smoke Test\",\"email\":\"smoke" + n + "@univ.edu\",\"password\":\"Secret123!\","
                + "\"universityId\":\"T" + n + "\",\"facultyId\":1,\"departmentId\":1,\"role\":\"STUDENT\"}";
        check("register", 201, post(anon, "/api/auth/register", reg).statusCode());
        check("duplicate register", 409, post(anon, "/api/auth/register", reg).statusCode());

        System.out.println("-- Search strategies");
        for (String q : new String[] {"name=Lab", "type=MEETING_ROOM", "facultyId=1", "departmentId=1",
                "location=Building", "minCapacity=10", "specs=ubuntu", "availableNow=true",
                "type=LABORATORY&minCapacity=10"}) {
            check("search " + q, 200, get(faculty, "/api/search/resources?" + q).statusCode());
        }
        check("student2 cannot see SE workstation",
                !get(student2, "/api/search/resources").body().contains("WS-01"));

        System.out.println("-- Reservations");
        String ws = id(get(student, "/api/search/resources?name=WS-01").body());
        String day = LocalDate.now().plusDays(30 + n % 300).toString();
        String slot = "{\"resourceId\":" + ws + ",\"startTime\":\"" + day + "T10:00:00\",\"endTime\":\""
                + day + "T11:00:00\",\"purpose\":\"smoke test\"}";
        var first = post(student, "/api/reservations", slot);
        var second = post(faculty, "/api/reservations", slot);
        check("student books", 201, first.statusCode());
        check("faculty requests same slot (pending may overlap)", 201, second.statusCode());
        check("end before start", 400, post(student, "/api/reservations",
                slot.replace("T11:00", "T09:00")).statusCode());
        String a = id(first.body()), b = id(second.body());

        var x = CompletableFuture.supplyAsync(() -> post(lab, "/api/lab/reservations/" + a + "/approve", null).statusCode());
        var y = CompletableFuture.supplyAsync(() -> post(lab2, "/api/lab/reservations/" + b + "/approve", null).statusCode());
        int r1 = x.join(), r2 = y.join();
        check("simultaneous approvals: exactly one wins (" + r1 + "/" + r2 + ")",
                (r1 == 200 && r2 == 409) || (r1 == 409 && r2 == 200));
        String winner = r1 == 200 ? a : b, loser = r1 == 200 ? b : a;
        var owner = r1 == 200 ? student : faculty;

        check("booking over approved slot", 409, post(student, "/api/reservations", slot).statusCode());
        check("reject without reason", 400, post(lab, "/api/lab/reservations/" + loser + "/reject",
                "{\"reason\":\"\"}").statusCode());
        check("reject with reason", 200, post(lab, "/api/lab/reservations/" + loser + "/reject",
                "{\"reason\":\"Slot taken\"}").statusCode());
        check("other user cannot cancel", 404, post(student2, "/api/reservations/" + winner + "/cancel", null).statusCode());
        check("owner cancels", 200, post(owner, "/api/reservations/" + winner + "/cancel", null).statusCode());
        var again = post(student, "/api/reservations", slot);
        check("slot is free after cancel", 201, again.statusCode());
        post(student, "/api/reservations/" + id(again.body()) + "/cancel", null);

        System.out.println("-- Logout");
        post(student, "/api/auth/logout", null);
        check("session invalid after logout", 401, get(student, "/api/profile").statusCode());

        System.out.println("\n" + passed + " passed, " + failed + " failed");
    }
}
