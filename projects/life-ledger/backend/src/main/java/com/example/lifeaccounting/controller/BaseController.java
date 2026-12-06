package com.example.lifeaccounting.controller;

import jakarta.servlet.http.HttpServletRequest;

abstract class BaseController {
    protected Long userId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }
}
