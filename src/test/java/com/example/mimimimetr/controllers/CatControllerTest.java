package com.example.mimimimetr.controllers;

import com.example.mimimimetr.entities.Cat;
import com.example.mimimimetr.entities.User;
import com.example.mimimimetr.services.CatServiceImpl;
import com.example.mimimimetr.services.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

@ExtendWith(MockitoExtension.class)
class CatControllerTest {

    @Mock
    private CatServiceImpl catService;
    @Mock
    private UserServiceImpl userService;

    private BCryptPasswordEncoder passwordEncoder;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        CatController controller = new CatController();
        controller.setCatService(catService);
        controller.setUserService(userService);
        controller.setPasswordEncoder(passwordEncoder);
        mockMvc = standaloneSetup(controller)
                .setViewResolvers(new InternalResourceViewResolver("/WEB-INF/views/", ".html"))
                .build();
    }

    @Test
    void anonymousSeesWelcomePage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("mimimimetr"));
    }

    @Test
    void userSeesPairOfCats() throws Exception {
        Cat first = cat(1L, "Куся", 0);
        Cat second = cat(2L, "Барсик", 0);
        when(userService.findUserByUsername("user")).thenReturn(user("user", "1 2", 0));
        when(catService.getCatById(1L)).thenReturn(first);
        when(catService.getCatById(2L)).thenReturn(second);

        mockMvc.perform(get("/").principal(() -> "user"))
                .andExpect(status().isOk())
                .andExpect(view().name("mimimimetr"))
                .andExpect(model().attribute("cat1", first))
                .andExpect(model().attribute("cat2", second));

        verify(userService).setQueue("user", 2);
    }

    @Test
    void voteIncreasesPopularityAndShowsNextPair() throws Exception {
        Cat voted = cat(3L, "Соус", 5);
        Cat next = cat(4L, "Муся", 0);
        when(userService.findUserByUsername("user")).thenReturn(user("user", "1 2 3 4", 2));
        when(catService.findCatById(3L)).thenReturn(voted);
        when(catService.getCatById(3L)).thenReturn(voted);
        when(catService.getCatById(4L)).thenReturn(next);

        mockMvc.perform(post("/").principal(() -> "user").param("catInfo", "3"))
                .andExpect(status().isOk())
                .andExpect(view().name("mimimimetr"))
                .andExpect(model().attribute("cat1", voted))
                .andExpect(model().attribute("cat2", next));

        assertThat(voted.getPopularity()).isEqualTo(6);
        verify(catService).saveCat(voted);
        verify(userService).setQueue("user", 4);
    }

    @Test
    void anonymousSeesTop10() throws Exception {
        List<Cat> top = List.of(cat(1L, "Куся", 10));
        when(catService.getTop10()).thenReturn(top);

        mockMvc.perform(get("/top10cats"))
                .andExpect(status().isOk())
                .andExpect(view().name("top10cats"))
                .andExpect(model().attribute("top10Cats", top));

        verify(userService, never()).setQueue(anyString(), anyInt());
    }

    @Test
    void registrationEncodesPasswordAndRedirects() throws Exception {
        when(catService.findAllOrderById()).thenReturn(List.of(cat(1L, "Куся", 0)));

        mockMvc.perform(post("/registration")
                        .param("username", "new")
                        .param("password", "secret"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService).addUser(captor.capture());

        User saved = captor.getValue();
        assertThat(saved.getUsername()).isEqualTo("new");
        assertThat(saved.getPassword()).isNotEqualTo("secret");
        assertThat(passwordEncoder.matches("secret", saved.getPassword())).isTrue();
        assertThat(saved.getCatOrder()).isEqualTo("1");
    }

    @Test
    void registrationRejectsDuplicateUsername() throws Exception {
        when(userService.findUserByUsername("user1")).thenReturn(user("user1", "1", 0));

        mockMvc.perform(post("/registration")
                        .param("username", "user1")
                        .param("password", "secret"))
                .andExpect(status().isOk())
                .andExpect(view().name("registration"))
                .andExpect(model().attributeExists("error"));

        verify(userService, never()).addUser(any());
    }

    private static Cat cat(long id, String name, int popularity) {
        Cat cat = new Cat(name, "cat" + id + ".jpg", popularity);
        cat.setId(id);
        return cat;
    }

    private static User user(String username, String order, int queue) {
        User user = new User();
        user.setUsername(username);
        user.setCatOrder(order);
        user.setQueue(queue);
        return user;
    }
}
