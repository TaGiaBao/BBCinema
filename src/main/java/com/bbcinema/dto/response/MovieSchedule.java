package com.bbcinema.dto.response;

import com.bbcinema.entity.Movie;
import com.bbcinema.entity.Showtime;

import java.util.List;

public record MovieSchedule(Movie movie, List<Showtime> showtimes) {
}
