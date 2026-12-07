package com.example.booking_film.repository.custom;

import com.example.booking_film.document.MovieDocument;
import com.example.booking_film.enums.MovieStatus;
import org.springframework.data.domain.Page;

public interface MovieSearchRepositoryCustom {
    Page<MovieDocument> searchMovies(String search, MovieStatus status, int page, int size, String sortBy, String direction);
}
