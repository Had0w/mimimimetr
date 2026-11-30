package com.example.mimimimetr.services;

import com.example.mimimimetr.dto.CatDto;
import com.example.mimimimetr.dto.PairDto;
import com.example.mimimimetr.entities.Cat;
import com.example.mimimimetr.entities.User;
import com.example.mimimimetr.repositories.CatRepository;
import com.example.mimimimetr.repositories.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class VotingService {

    private final UserRepository userRepository;
    private final CatRepository catRepository;

    public VotingService(UserRepository userRepository, CatRepository catRepository) {
        this.userRepository = userRepository;
        this.catRepository = catRepository;
    }

    @Transactional
    public PairDto getPair(String username) {
        User user = requireUser(username);
        String[] order = getOrCreateOrder(user);
        int total = order.length;
        int queue = user.getQueue();

        if (total == 0 || queue >= total) {
            return new PairDto(true, null, null, total, total, 100);
        }

        Cat cat1 = requireCat(Long.parseLong(order[queue]));
        Cat cat2 = requireCat(Long.parseLong(order[Math.min(queue + 1, total - 1)]));
        int answered = Math.min(queue, total);
        int progress = (int) Math.round(answered * 100.0 / total);

        return new PairDto(false, CatDto.from(cat1), CatDto.from(cat2), answered, total, progress);
    }

    @Transactional
    public PairDto vote(String username, long catId) {
        User user = requireUser(username);
        String[] order = getOrCreateOrder(user);
        int queue = user.getQueue();

        if (queue < order.length) {
            long firstId = Long.parseLong(order[queue]);
            long secondId = Long.parseLong(order[Math.min(queue + 1, order.length - 1)]);
            if (catId != firstId && catId != secondId) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cat is not in the current pair");
            }

            Cat cat = requireCat(catId);
            cat.setPopularity(cat.getPopularity() + 1);
            catRepository.save(cat);

            user.setQueue(queue + 2);
            userRepository.save(user);
        }

        return getPair(username);
    }

    @Transactional
    public String buildOrder() {        List<Long> ids = catRepository.findAllOrderById().stream()
                .map(Cat::getId)
                .collect(Collectors.toList());
        Collections.shuffle(ids);
        return ids.stream().map(String::valueOf).collect(Collectors.joining(" "));
    }

    @Transactional
    public void restart(String username) {
        User user = requireUser(username);
        user.setQueue(0);
        user.setCatOrder(buildOrder());
        userRepository.save(user);
    }

    private String[] getOrCreateOrder(User user) {
        String order = user.getCatOrder();
        if (order == null || order.isBlank()) {
            order = buildOrder();
            user.setCatOrder(order);
            userRepository.save(user);
        }
        return order.split("\\s+");
    }

    private User requireUser(String username) {
        User user = userRepository.findUserByUsername(username);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found");
        }
        return user;
    }

    private Cat requireCat(long id) {
        return catRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cat " + id + " not found"));
    }
}
