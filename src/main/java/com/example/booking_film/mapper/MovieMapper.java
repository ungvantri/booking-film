package com.example.booking_film.mapper;

import com.example.booking_film.document.MovieDocument;
import com.example.booking_film.dto.request.MovieRequest;
import com.example.booking_film.dto.response.MovieDTO;
import com.example.booking_film.entity.Genre;
import com.example.booking_film.entity.Movie;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Collections;
import java.util.List;

@Mapper(componentModel = "spring")
public interface MovieMapper {
    @Mapping(target = "genreNames", expression = "java(mapGenreNames(movie.getGenres()))")
    MovieDTO toDto(Movie movie);

    List<MovieDTO> toDtoList(List<Movie> movies);

    Movie toEntity(MovieRequest request);

    MovieDTO toDto(MovieDocument document);

    List<MovieDTO> toDtoListFromDocuments(List<MovieDocument> documents);

    @Mapping(target = "genreNames", expression = "java(mapGenreNames(movie.getGenres()))")
    MovieDocument toDocument(Movie movie);

    default List<String> mapGenreNames(List<Genre> genres) {
        if (genres == null) {
            return Collections.emptyList();
        }
        return genres.stream().map(Genre::getName).toList();
    }
}
