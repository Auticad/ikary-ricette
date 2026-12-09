package com.ikary.multidb.dto;

import com.ikary.multidb.entity.Course;

/** Scheda di una ricetta citata dal chatbot (link al dettaglio nel frontend). */
public record ChatRecipeDto(Long id, String name, String imageUrl, Course course) {
}
