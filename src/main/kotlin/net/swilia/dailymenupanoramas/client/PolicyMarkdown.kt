package net.swilia.dailymenupanoramas.client

import net.minecraft.text.Text
import net.minecraft.util.Formatting

//? if <26.1 {
internal typealias PolicyText = Text
//?} else {
/*internal typealias PolicyText = net.minecraft.network.chat.Component
*///?}

internal fun policyLine(raw: String): PolicyText {
    val line = raw.trim()
    val content = when {
        line.startsWith("## ") -> inlinePolicyText(line.removePrefix("## "))
        line.startsWith("# ") -> inlinePolicyText(line.removePrefix("# "))
        line.startsWith("- ") -> Text.literal("- ").append(inlinePolicyText(line.removePrefix("- ")))
        else -> inlinePolicyText(line)
    }
    return when {
        //? if <26.1 {
        line.startsWith("## ") -> content.copy().formatted(Formatting.GOLD)
        line.startsWith("# ") -> content.copy().formatted(Formatting.GOLD, Formatting.BOLD)
        //?} else {
        /*line.startsWith("## ") -> content.copy().withStyle(Formatting.GOLD)
        line.startsWith("# ") -> content.copy().withStyle(Formatting.GOLD, Formatting.BOLD)
        *///?}
        else -> content
    }
}

private fun inlinePolicyText(value: String): PolicyText {
    val out = Text.empty()
    var bold = false
    for (part in value.split("**")) {
        if (part.isNotEmpty()) {
            val piece = Text.literal(part)
            //? if <26.1 {
            out.append(if (bold) piece.copy().formatted(Formatting.BOLD) else piece)
            //?} else {
            /*out.append(if (bold) piece.copy().withStyle(Formatting.BOLD) else piece)
            *///?}
        }
        bold = !bold
    }
    return out
}