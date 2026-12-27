package com.animelist.repository;

import com.animelist.model.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    @Query("SELECT o FROM Order o WHERE o.user.id = :id")
    List<Order> getOrdersByUserId(Long id);

    @EntityGraph(attributePaths = {"anime", "anime.series"})
    List<Order> findAllByUserId(Long userId);

    Optional<Order> findByUserLoginAndAnimeId(String login, Long animeId);
}
