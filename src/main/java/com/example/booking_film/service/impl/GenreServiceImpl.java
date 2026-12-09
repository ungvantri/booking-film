package com.example.booking_film.service.impl;

import com.example.booking_film.customexception.BadRequestException;
import com.example.booking_film.customexception.ResourceInUseException;
import com.example.booking_film.customexception.ResourceNotFoundException;
import com.example.booking_film.dto.event.MovieSyncPayload;
import com.example.booking_film.dto.response.GenreDTO;
import com.example.booking_film.entity.Genre;
import com.example.booking_film.entity.OutboxEvent;
import com.example.booking_film.enums.SyncAction;
import com.example.booking_film.mapper.GenreMapper;
import com.example.booking_film.repository.GenreRepository;
import com.example.booking_film.repository.OutboxEventRepository;
import com.example.booking_film.service.GenreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Service
public class GenreServiceImpl implements GenreService {
    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private GenreMapper genreMapper;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    @Cacheable(value = "genres", key = "'all'")
    public List<GenreDTO> getAllGenres() {
        List<Genre> genres = genreRepository.findAll();
        return genreMapper.toDTO(genres);
    }

    @Override
    @CacheEvict(value = "genres", allEntries = true)
    @Transactional
    public GenreDTO createGenre(GenreDTO request) {
        Genre genre = genreMapper.toEntity(request);
        genre.setId(null);
        Genre saved = genreRepository.save(genre);
        return genreMapper.toDTO(saved);
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = "genres", allEntries = true),
            @CacheEvict(value = {"movie_detail", "movies_now_showing", "movies_coming_soon", "movies_filter"}, allEntries = true)
    })
    @Transactional
    public GenreDTO updateGenre(Long id, GenreDTO request) {
        Genre genre = genreRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thể loại phim có id: " + id));
        genre.setName(request.getName());
        Genre saved = genreRepository.save(genre);
        if (saved.getMovies() != null && !saved.getMovies().isEmpty()) {
            List<OutboxEvent> outboxEvents = saved.getMovies().stream()
                    .map(movie -> OutboxEvent.builder()
                            .aggregateType("movie")
                            .aggregateId(String.valueOf(movie.getId()))
                            .eventType(SyncAction.UPSERT.name())
                            .payload(objectMapper.writeValueAsString(
                                    new MovieSyncPayload(movie.getId(), SyncAction.UPSERT)))
                            .build())
                    .toList();
            outboxEventRepository.saveAll(outboxEvents);
        }
        return genreMapper.toDTO(saved);
    }

    @Override
    @CacheEvict(value = "genres", allEntries = true)
    @Transactional
    public void deleteGenre(Long id) {
        Genre genre = genreRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thể loại phim có id: " + id));
        if(!genre.getMovies().isEmpty()) {
            throw new ResourceInUseException("Không được xóa vì vẫn còn tồn tại phim có thể loại này");
        }
        genreRepository.deleteById(id);
    }
}
