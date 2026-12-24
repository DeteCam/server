package io.github.detecam.room;

import java.util.List;

import jakarta.validation.constraints.NotNull;

/** size는 가로, 세로, 높이(m)다. */
public record Room(@NotNull Long id, @NotNull String name, @NotNull Space space, @NotNull List<Double> size) {
}
