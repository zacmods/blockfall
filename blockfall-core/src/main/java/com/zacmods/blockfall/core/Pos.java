package com.zacmods.blockfall.core;

/**
 * A cell position on the board. x runs left to right from 0, y runs bottom to top from 0,
 * so y matches Minecraft's "up" direction.
 */
public record Pos(int x, int y) {
}
