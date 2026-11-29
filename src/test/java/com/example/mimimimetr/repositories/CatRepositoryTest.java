package com.example.mimimimetr.repositories;

import com.example.mimimimetr.entities.Cat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class CatRepositoryTest {

    @Autowired
    private CatRepository catRepository;

    private Cat first;

    @BeforeEach
    void init() {
        first = catRepository.save(new Cat("Куся", "1", 10));
        catRepository.save(new Cat("Филя", "2", 9));
        catRepository.save(new Cat("Тосик", "3", 8));
    }

    @Test
    void findById() {
        Cat cat = catRepository.findById(first.getId()).orElseThrow();
        assertEquals(first.getId(), cat.getId());
    }

    @Test
    void findByOrderByPopularityDesc() {
        List<Cat> catList = catRepository.findByOrderByPopularityDesc();
        assertTrue(catList.get(0).getPopularity() >= catList.get(1).getPopularity());
        assertTrue(catList.size() <= 10);
    }

    @Test
    void findAllOrderById() {
        List<Cat> catList = catRepository.findAllOrderById();
        assertTrue(catList.get(0).getId() < catList.get(1).getId());
    }

    @Test
    void getCountOfCat() {
        assertEquals(3, catRepository.getCountOfCat());
    }
}
