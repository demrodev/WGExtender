package me.demro.wgextender.listener;

import java.util.List;

public record ParsedRegionCommand(Type type, List<String> arguments) {

    public enum Type {
        CLAIM,
        DEFINE,
        REDEFINE,
        FLAG
    }
}
