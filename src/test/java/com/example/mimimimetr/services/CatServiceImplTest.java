package com.example.mimimimetr.services;

import com.example.mimimimetr.entities.Cat;
import com.example.mimimimetr.repositories.CatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.persistence.EntityNotFoundException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatServiceImplTest {

    @Mock
    private CatRepository catRepository;
    private CatServiceImpl underTest;

    @BeforeEach
    public void setUp() {
        underTest = new CatServiceImpl();
        underTest.setCatRepository(catRepository);
    }

    @Test
    void getAllCat() {
        underTest.getAllCat();
        verify(catRepository).findAll();
    }

    @Test
    void findCatById() {
        long id = 1L;
        Cat cat = new Cat("Филя", "1", 10);
        when(catRepository.findById(id)).thenReturn(Optional.of(cat));

        Cat actual = underTest.findCatById(id);

        assertThat(actual).isEqualTo(cat);
        verify(catRepository).findById(id);
    }

    @Test
    void findCatByIdThrowsWhenMissing() {
        when(catRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> underTest.findCatById(99L))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void getTop10() {
        underTest.getTop10();
        verify(catRepository).findByOrderByPopularityDesc();
    }

    @Test
    void saveCat() {
        Cat cat = new Cat("Филя", "1", 10);

        underTest.saveCat(cat);

        verify(catRepository).save(cat);
    }

    @Test
    void findAllOrderById() {
        underTest.findAllOrderById();
        verify(catRepository).findAllOrderById();
    }

    @Test
    void getCatById() {
        Cat cat = new Cat("Филя", "1", 10);
        when(catRepository.findById(1L)).thenReturn(Optional.of(cat));

        assertThat(underTest.getCatById(1L)).isEqualTo(cat);
        verify(catRepository).findById(1L);
    }

    @Test
    void getCatCount() {
        underTest.getCatCount();
        verify(catRepository).getCountOfCat();
    }
}
