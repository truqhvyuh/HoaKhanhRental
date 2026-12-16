
package com.hoakhanh.rental.model.dto.listing;

import com.hoakhanh.rental.model.entity.listing.RoomPhoto;
public record RoomPhotoResponse(
        Long id,
        String url
) {
    public static RoomPhotoResponse from(RoomPhoto photo) {
        return new RoomPhotoResponse(
                photo.getId(),
                "/uploads/rooms/" + photo.getFilename()
        );
    }
}
