package com.example.mimimimetr.controllers;

import com.example.mimimimetr.entities.Cat;
import com.example.mimimimetr.entities.User;
import com.example.mimimimetr.services.CatServiceImpl;
import com.example.mimimimetr.services.UserServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class CatController {
    private CatServiceImpl catService;
    private UserServiceImpl userService;
    private PasswordEncoder passwordEncoder;

    @Autowired
    public void setCatService(CatServiceImpl catService) {
        this.catService = catService;
    }

    @Autowired
    public void setUserService(UserServiceImpl userService) {
        this.userService = userService;
    }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public String getCats(Model model, Principal principal) {
        if (principal == null) {
            return "mimimimetr";
        }

        User user = userService.findUserByUsername(principal.getName());
        int queue = user.getQueue();
        String[] order = getOrder(user).split("\\s+");

        if (queue >= order.length) {
            return getTop10Cats(model, principal); // все коты показаны — уходим на финиш
        }

        Cat cat1 = catService.getCatById(Long.parseLong(order[queue]));
        Cat cat2 = catService.getCatById(Long.parseLong(order[Math.min(queue + 1, order.length - 1)]));

        userService.setQueue(principal.getName(), queue + 2);

        model.addAttribute("cat1", cat1);
        model.addAttribute("cat2", cat2);
        return "mimimimetr";
    }

    @PostMapping
    @Transactional
    public String putCat(Model model, Principal principal,
                         @RequestParam(value = "catInfo", required = false) Long catId) {
        if (principal == null) {
            return "redirect:/";
        }

        if (catId != null) { // выбранный кот увеличивает свою популярность
            Cat cat = catService.findCatById(catId);
            cat.setPopularity(cat.getPopularity() + 1);
            catService.saveCat(cat);
        }

        return getCats(model, principal);
    }

    @GetMapping("top10cats")
    public String getTop10Cats(Model model, Principal principal) {
        model.addAttribute("top10Cats", catService.getTop10());

        if (principal != null) {
            userService.setQueue(principal.getName(), 0); // очередь возвращается к 0
            userService.setOrder(principal.getName(), getOrderCat()); // новый порядок котов
        }

        return "top10cats";
    }

    @GetMapping("/registration")
    public String registrationForm(Model model) {
        model.addAttribute("user", new User());
        return "registration";
    }

    @PostMapping("/registration")
    public String registrationForm(@ModelAttribute("user") User user, Model model) {
        if (user.getUsername() == null || user.getUsername().isBlank()
                || user.getPassword() == null || user.getPassword().isBlank()) {
            model.addAttribute("error", "Имя пользователя и пароль обязательны");
            return "registration";
        }
        if (userService.findUserByUsername(user.getUsername()) != null) {
            model.addAttribute("error", "Пользователь с таким именем уже существует");
            return "registration";
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setCatOrder(getOrderCat()); // пользователю назначается порядок котов
        userService.addUser(user);
        return "redirect:/";
    }

    /**
     * Возвращает порядок котов пользователя, назначая новый, если он ещё не задан.
     */
    private String getOrder(User user) {
        String order = user.getCatOrder();
        if (order == null || order.isBlank()) {
            order = getOrderCat();
            userService.setOrder(user.getUsername(), order);
        }
        return order;
    }

    /**
     * Перемешивает порядок котов для каждого отдельного пользователя.
     */
    public String getOrderCat() {
        List<Long> orderCat = catService.findAllOrderById().stream()
                .map(Cat::getId)
                .collect(Collectors.toList());
        java.util.Collections.shuffle(orderCat);
        return orderCat.stream().map(String::valueOf).collect(Collectors.joining(" "));
    }
}
