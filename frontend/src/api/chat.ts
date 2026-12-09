/** Tipi e path allineati a ChatController (package com.ikary.multidb.controller). */
import type { Course } from "./recipes";

/** ChatStatusDto */
export interface ChatStatus {
  /** false se il backend non ha la chiave OpenAI */
  enabled: boolean;
  remainingToday: number;
  maxPerDay: number;
}

/** ChatRecipeDto: ricetta citata nella risposta */
export interface ChatRecipe {
  id: number;
  name: string;
  imageUrl: string | null;
  course: Course | null;
}

/** ChatReplyDto */
export interface ChatReply {
  answer: string;
  recipes: ChatRecipe[];
  outOfScope: boolean;
  remainingToday: number;
}

export const chatPath = "/chat";
export const chatStatusPath = "/chat/status";
export const MAX_MESSAGE_LENGTH = 500;

export const EXAMPLE_QUESTIONS = [
  "Cosa posso cucinare con uova e zucchine?",
  "Come si prepara la carbonara?",
  "Quali dessert ci sono nel catalogo?",
  "Un contorno pronto in meno di 30 minuti?",
];
