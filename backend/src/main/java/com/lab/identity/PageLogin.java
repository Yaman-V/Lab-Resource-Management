package com.lab.identity;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;

/** Logs a visitor in from a page. request.login is carried out by Spring Security, with the same rules as the API login. */
final class PageLogin {
    private PageLogin() {}

    static void login(HttpServletRequest request, String email, String password) throws ServletException {
        if (request.getRemoteUser() != null) {
            request.logout(); // request.login refuses to replace an account that is still logged in
        }
        request.login(email, password);
        request.changeSessionId(); // a session id known before login must not stay valid after it
    }
}
