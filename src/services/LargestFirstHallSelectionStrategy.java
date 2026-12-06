package services;

import model.Hall;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Default strategy: use the largest free halls first to keep the number of rooms low. */
public class LargestFirstHallSelectionStrategy implements HallSelectionStrategy {
    @Override
    public List<Hall> selectHalls(List<Hall> availableHalls, int requiredSeats) {
        List<Hall> sorted = availableHalls.stream()
                .sorted(Comparator.comparingInt(Hall::capacity).reversed())
                .toList();
        List<Hall> selected = new ArrayList<>();
        int capacity = 0;
        for (Hall hall : sorted) {
            selected.add(hall);
            capacity += hall.capacity();
            if (capacity >= requiredSeats) return List.copyOf(selected);
        }
        return List.of();
    }
}
