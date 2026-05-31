package com.medvet.shared.utils;

public interface IMapper<Entity, RequestDTO, ResponseDTO> {
    ResponseDTO toResponseDTO(Entity entity);

    Entity toEntity(RequestDTO dto);

    void updateEntity(RequestDTO dto, Entity entity);
}
