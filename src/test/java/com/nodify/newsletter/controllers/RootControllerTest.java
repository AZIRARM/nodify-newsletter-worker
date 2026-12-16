package com.nodify.newsletter.controllers;

import org.junit.jupiter.api.Test;
import com.nodify.newsletter.controller.RootController;

import static org.junit.jupiter.api.Assertions.*;

class RootControllerTest {

    @Test
    void root_redirectsToDashboard() {
        RootController controller = new RootController();

        assertEquals("redirect:/api/dashboard", controller.root());
    }
}