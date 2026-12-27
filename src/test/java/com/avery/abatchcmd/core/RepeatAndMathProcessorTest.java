package com.avery.abatchcmd.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RepeatAndMathProcessorTest {
    @Test
    void evaluatesInlineMathExpressions() {
        assertEquals("give @s glass 138", RepeatAndMathProcessor.evaluateInlineMath("give @s glass {{64*2+10}}"));
        assertEquals("give @s stone 20", RepeatAndMathProcessor.evaluateInlineMath("give @s stone {{(10+30)/2}}"));
        assertEquals("give @s stone {{1/0}}", RepeatAndMathProcessor.evaluateInlineMath("give @s stone {{1/0}}"));
    }

    @Test
    void expandsRepeatDirective() {
        assertEquals(
            List.of("/give @s glass 64", "/give @s glass 64", "/give @s glass 64"),
            RepeatAndMathProcessor.expandLine("repeat 3: /give @s glass 64")
        );
    }
}
