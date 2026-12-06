package services;

import model.Hall;
import java.util.List;

/** Extension point for alternative ways of selecting halls for one examination. */
public interface HallSelectionStrategy {
    List<Hall> selectHalls(List<Hall> availableHalls, int requiredSeats);
}
