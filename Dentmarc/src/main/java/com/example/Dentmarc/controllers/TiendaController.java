package com.example.Dentmarc.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class TiendaController {

    @GetMapping("/carrito")
    public String mostrarCarrito() {
        return "carrito";
    }

    @GetMapping("/cuenta")
    public String mostrarCuenta() {
        return "cuenta";
    }
}