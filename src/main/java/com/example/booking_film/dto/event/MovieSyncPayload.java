package com.example.booking_film.dto.event;

import com.example.booking_film.enums.SyncAction;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovieSyncPayload {
    private Long movieId;
    private SyncAction action;
}
