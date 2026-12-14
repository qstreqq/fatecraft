package com.fatecraft.choice;

@FunctionalInterface
public interface ChoiceEffect {
    void apply(ChoiceContext ctx);

    static ChoiceEffect none() {
        return ctx -> {};
    }
}
